package dev.solocoding.components.url.service.impl;

import jakarta.enterprise.context.ApplicationScoped;

import dev.solocoding.components.url.entity.Url;
import dev.solocoding.components.url.repository.UrlRepository;
import dev.solocoding.exception.ServiceException;
import dev.solocoding.exception.ServiceExceptionEnum;
import io.quarkus.cache.CacheInvalidate;
import io.quarkus.cache.CacheKey;
import io.quarkus.cache.CacheResult;
import lombok.RequiredArgsConstructor;

/**
 * CDI-proxied cache boundary for URL lookups.
 * <p>
 * Interceptors only run on calls that cross a bean boundary, so the cache
 * annotations live here instead of on a self-invoked method.
 * The cached entity is never returned to callers directly; the service copies
 * it into a DTO and re-checks expiry on every call.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class UrlLookupCache {

    private static final String URL_CACHE = "url-cache";

    private final UrlRepository repo;

    @CacheResult(cacheName = URL_CACHE)
    public Url getByShortUrl(@CacheKey String shortUrl) {
        return repo.findByShortUrl(shortUrl)
                .orElseThrow(() -> new ServiceException(ServiceExceptionEnum.URL_NOT_FOUND));
    }

    @CacheInvalidate(cacheName = URL_CACHE)
    public void invalidate(@CacheKey String shortUrl) {
        // No body: the interceptor evicts the key after this method returns.
    }
}
