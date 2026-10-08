package com.travelplan.userservice.services;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Collection;
import java.util.Date;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    @Value("${JWT_SECRET:OCrqccdQvKUFRbhgyhLRoiRYOTUlcY1WBSOXmFuzK0j}")
    private String SECRET_KEY;

    public static final long EXPIRATION_TIME = 1000L * 60 * 60 * 24 * 30; // 30 day

    public String generateToken(String userId, String username, Collection<String> authorities) {
        return Jwts.builder()
                .subject(userId)
                .claims(Map.of(
                        "username", username,
                        "authorities", authorities))
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(getSignInKey())
                .compact();
    }

    private Key getSignInKey() {
        byte[] keyBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}