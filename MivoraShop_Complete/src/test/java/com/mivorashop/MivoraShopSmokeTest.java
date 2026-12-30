package com.mivorashop;

import com.mivorashop.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MivoraShopSmokeTest {

    @Test
    void apiExceptionStoresStatusAndMessage() {
        ApiException ex = ApiException.badRequest("Invalid input");
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("Invalid input", ex.getMessage());
    }
}
