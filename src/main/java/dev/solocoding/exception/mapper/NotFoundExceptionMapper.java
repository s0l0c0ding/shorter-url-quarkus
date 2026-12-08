package dev.solocoding.exception.mapper;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;

import jakarta.ws.rs.ext.ExceptionMapper;

import jakarta.ws.rs.ext.Provider;

import java.util.Optional;

import dev.solocoding.exception.ServiceExceptionEnum;
import dev.solocoding.exception.error.ApiError;
import io.vertx.core.http.HttpServerRequest;
import lombok.extern.slf4j.Slf4j;

@Provider
@Slf4j
public class NotFoundExceptionMapper implements ExceptionMapper<NotFoundException> {

    @Context
    HttpServerRequest request;

    @Override
    public Response toResponse(NotFoundException exception) {
        String method = Optional.ofNullable(request).map(HttpServerRequest::method).map(Object::toString).orElse("unknown");
        String path = Optional.ofNullable(request).map(HttpServerRequest::path).orElse("unknown");
        log.warn("Unmatched path: {} {}", method, path);
        return Response.status(ServiceExceptionEnum.URL_NOT_FOUND.getHttpStatus())
                        .entity(new ApiError(ServiceExceptionEnum.URL_NOT_FOUND.getCode(), ServiceExceptionEnum.URL_NOT_FOUND.name(), ServiceExceptionEnum.URL_NOT_FOUND.getDescription()))
                        .build();
    }
}
