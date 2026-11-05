package com.travelplan.travelservice.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InternalAuthValidationService {

    @Value("${INTERNAL_AUTH_SECRET:693ef55ae042e766901239d34551023c0f1b7ad63fb0c40fc58c3fba80960454}")
    private String expectedSecret;

    public void verifyInernalAuth(final String providedSecret) {
        if (providedSecret == null ||
                !MessageDigest.isEqual(
                        expectedSecret.getBytes(StandardCharsets.UTF_8),
                        providedSecret.getBytes(StandardCharsets.UTF_8))) {

            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
    }

}