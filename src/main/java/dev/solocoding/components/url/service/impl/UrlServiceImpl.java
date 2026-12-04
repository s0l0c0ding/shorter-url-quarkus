package dev.solocoding.components.url.service.impl;

import static dev.solocoding.common.Constants.EXPIRE_RETENTION_DAYS;
import static dev.solocoding.common.Constants.REDIRECT_COUNTER;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.enterprise.context.ApplicationScoped;

import org.bson.types.ObjectId;

import dev.solocoding.common.CountryCount;
import dev.solocoding.components.ip.dto.IpDto;
import dev.solocoding.components.ip.service.IpService;
import dev.solocoding.components.request.service.RequestDetails;
import dev.solocoding.components.ratelimit.service.RateLimitService;
import dev.solocoding.components.url.dto.UrlDto;
import dev.solocoding.components.url.entity.Url;
import dev.solocoding.components.url.repository.UrlRepository;
import dev.solocoding.components.url.service.UrlService;
import dev.solocoding.components.url.service.UrlValidation;
import dev.solocoding.exception.ServiceException;
import dev.solocoding.exception.ServiceExceptionEnum;
import io.quarkus.panache.common.Page;
import io.quarkus.vertx.ConsumeEvent;
import io.vertx.mutiny.core.eventbus.EventBus;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class UrlServiceImpl implements UrlService, UrlValidation {

    private final UrlRepository repo;
    private final IpService ipService;
    private final RequestDetails requestDetails;
    private final EventBus bus;
    private final RateLimitService rateLimitService;
    private final UrlLookupCache urlCache;

    @Override
    public UrlDto getUrlByShortUrl(String shortUrl) {
        Url url = urlCache.getByShortUrl(shortUrl);
        checkExpiry(url);
        return new UrlDto(url);
    }

    @Override
    public UrlDto saveUrl(UrlDto dto) {
        isValidUrl(dto);
        var entity = new Url(dto, resolveExpireTime(dto.getExpireTime()));
        ObjectId id = new ObjectId();
        entity.setId(id);
        entity.setShortUrl(id.toHexString().substring(18, 24));
        repo.persist(entity);
        return new UrlDto(entity);
    }

    @Override
    public UrlDto savePublicUrl(UrlDto dto) {
        isValidUrl(dto);
        ObjectId reservation = rateLimitService.reserve(requestDetails.getRemoteAddress());
        try {
            var publicDto = new UrlDto();
            publicDto.setFullUrl(dto.getFullUrl());
            publicDto.setExpireTime(ZonedDateTime.now(ZoneOffset.UTC).plusDays(7));
            return saveUrl(publicDto);
        } catch (RuntimeException e) {
            rateLimitService.release(reservation);
            throw new ServiceException(ServiceExceptionEnum.INTERNAL_ERROR, "");
        }
    }


    private ZonedDateTime resolveExpireTime(ZonedDateTime expireTime) {
        isValidExpireTime(expireTime);
        if (Objects.isNull(expireTime)) return ZonedDateTime.now(ZoneOffset.UTC).plusDays(DEFAULT_EXPIRE_DAYS);
        return expireTime;
    }

    @Override
    public void deleteUrlById(String id) {
        if (ObjectId.isValid(id)) {
            var url = Optional.ofNullable(repo.findById(new ObjectId(id))).orElseThrow(() -> new ServiceException(ServiceExceptionEnum.URL_NOT_FOUND));
            repo.deleteById(url.getId());
            urlCache.invalidate(url.getShortUrl());
        }
    }

    @Override
    public UrlDto getAndRedirect(String shortUrl) {
        Url url = checkExistence(shortUrl);
        checkExpiry(url);
        bus.publish(REDIRECT_COUNTER, url);
        return new UrlDto(url);
    }
    
    @ConsumeEvent(value = REDIRECT_COUNTER)
    public void updateCounter(Url url) {
        IpDto ipDto = ipService.getByIp(requestDetails.getRemoteAddress());
        List <CountryCount> countryCountList = updateCountryCountList(url, ipDto);
        url.setCountryCountList(countryCountList);
        url.setCount(url.getCount() + 1);
        repo.update(url);
    }
    
    @Override
    public UrlDto updateUrlByShortId(String shortUrl, UrlDto dto) {
        isValidUrl(dto);
        var entity = checkExistence(shortUrl);
        checkExpiry(entity);
        entity.setFullUrl(dto.getFullUrl());
        repo.update(entity);
        urlCache.invalidate(shortUrl);
        return new UrlDto(entity);
    }
    
    @Override
    public List<UrlDto> getAll(int index, int size) {
        List<Url> urls  = repo.findAll().page(Page.of(index, size)).list();
        return urls.stream().map(UrlDto::new).collect(Collectors.toList());
    }

    private Url checkExistence(String shortUrl) {
        return repo.findByShortUrl(shortUrl).orElseThrow(() -> new ServiceException(ServiceExceptionEnum.URL_NOT_FOUND));
    }

    private List<CountryCount> updateCountryCountList(Url url, IpDto ipDto){
        final List<CountryCount> outList = new LinkedList<>();

        if(Objects.nonNull(url.getCountryCountList()) && ! url.getCountryCountList().isEmpty()){
            outList.addAll(url.getCountryCountList());
        }

        if(Objects.nonNull(ipDto.getId())) {
           IntStream.range(0, outList.size()).filter(i -> outList.get(i).getCountry().contentEquals(ipDto.getCountryCode()))
                                            .findFirst()
                                            .ifPresentOrElse(i -> {
                                                final CountryCount countryUpdate = outList.get(i);
                                                countryUpdate.setCount(countryUpdate.getCount() + 1);
                                                outList.set(i, countryUpdate);
                                            },
                                            ()-> outList.add(new CountryCount(ipDto.getCountryCode(), 1)));
        }

        return outList;
    }

    private void checkExpiry(Url url) {
        if (isExpiredForDays(url.getExpireTime(), EXPIRE_RETENTION_DAYS)) {
            repo.delete(url);
            throw new ServiceException(ServiceExceptionEnum.EXPIRED_DELETED);
        }
        if (isExpired(url.getExpireTime())) {
            throw new ServiceException(ServiceExceptionEnum.EXPIRED_URL, url.getExpireTime().toString());
        }
    }

    @Override
    public UrlDto extendExpiration(String shortUrl, long days) {
        var url  = checkExistence(shortUrl);
        url.setExpireTime(ZonedDateTime.now(ZoneOffset.UTC).plusDays(days));
        repo.update(url);
        urlCache.invalidate(shortUrl);
        return new UrlDto(url);
    }
}