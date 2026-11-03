package com.travel_plan.booking_service.config;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import feign.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class FeignClientConfiguration {

    @Bean
    public ErrorDecoder customFeignErrorDecoder() {
        return new CustomFeignErrorDecoder();
    }
}

class CustomFeignErrorDecoder implements ErrorDecoder {

    private static final Logger logger = LoggerFactory.getLogger(CustomFeignErrorDecoder.class);

    @Override
    public Exception decode(String methodKey, Response response) {
        HttpStatus status = HttpStatus.valueOf(response.status());
        String responseBody = extractResponseBody(response);

        // Log error details
        logger.error("Feign client error. Method: {}, Status: {}, Body: {}",
                methodKey, status, responseBody);

        switch (status) {
            case BAD_REQUEST:
                return new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid request: " + responseBody);

            case UNAUTHORIZED:
                return new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Unauthorized access");

            case FORBIDDEN:
                return new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Access forbidden");

            case NOT_FOUND:
                return new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Resource not found");

            case INTERNAL_SERVER_ERROR:
                return new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Internal server error");

            default:
                return new ResponseStatusException(
                        status,
                        "Unexpected error: " + responseBody);
        }
    }

    private String extractResponseBody(Response response) {
        if (response.body() == null) {
            return "No response body";
        }

        try {
            return new String(response.body().asInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            logger.error("Failed to read response body", ex);
            return "Error reading response body";
        }
    }
}
