package com.chp.chpers.service.impl;

import com.chp.chpers.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

@Service
@Slf4j
public class JwtServiceImpl implements JwtService {

    @Value("${jwt.secret.key}")
    private String secretKey;

    @Value("${jwt.expiration}")
    @Setter
    private String jwtExpiration;

    @Value("${jwt.refresh.expiration}")
    @Setter
    private String jwtRefreshExpiration;

    private Key getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private long parseDuration(String duration) {
        if (duration.endsWith("ms")) {
            return Long.parseLong(duration.replace("ms", ""));
        }
        if (duration.endsWith("s")) {
            return Duration.ofSeconds(Long.parseLong(duration.replace("s", ""))).toMillis();
        }
        if (duration.endsWith("m")) {
            return Duration.ofMinutes(Long.parseLong(duration.replace("m", ""))).toMillis();
        }
        if (duration.endsWith("h")) {
            return Duration.ofHours(Long.parseLong(duration.replace("h", ""))).toMillis();
        }
        if (duration.endsWith("d")) {
            return Duration.ofDays(Long.parseLong(duration.replace("d", ""))).toMillis();
        }
        return Long.parseLong(duration);
    }

    @Override
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    @Override
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    @Override
    public String extractSubject(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    @Override
    public String generateAccessToken(Map<String, Object> extraClaims, Authentication authentication) {
        return generateAccessToken(authentication.getName(), extraClaims);
    }

    @Override
    public String generateAccessToken(String subject, Map<String, Object> extraClaims) {
        long expMs = parseDuration(jwtExpiration);
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    @Override
    public String generateRefreshToken(Map<String, Object> extraClaims, Authentication authentication) {
        return generateRefreshToken(authentication.getName(), extraClaims);
    }

    @Override
    public String generateRefreshToken(String subject, Map<String, Object> extraClaims) {
        long expMs = parseDuration(jwtRefreshExpiration);
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    @Override
    public boolean isTokenValid(String token, String subject) {
        final String tokenSub = extractSubject(token);
        return tokenSub.equals(subject) && !isTokenExpired(token);
    }


    @Override
    public boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration)
                .before(new Date(System.currentTimeMillis()));
    }
}