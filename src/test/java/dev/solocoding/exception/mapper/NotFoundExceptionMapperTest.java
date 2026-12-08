package dev.solocoding.exception.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.Test;

import dev.solocoding.exception.ServiceExceptionEnum;
import dev.solocoding.exception.error.ApiError;

class NotFoundExceptionMapperTest {

    @Test
    // AC-1.2, AC-1.3
    void shouldReturn404WithApiErrorWhenNotFoundExceptionHandled() {
        Response response = new NotFoundExceptionMapper().toResponse(new NotFoundException("unmatched"));

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
        ApiError error = assertInstanceOf(ApiError.class, response.getEntity());
        assertEquals(ServiceExceptionEnum.URL_NOT_FOUND.getCode(), error.getCode());
        assertEquals(ServiceExceptionEnum.URL_NOT_FOUND.name(), error.getName());
        assertEquals(ServiceExceptionEnum.URL_NOT_FOUND.getDescription(), error.getDescription());
    }
}
