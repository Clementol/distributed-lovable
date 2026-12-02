package com.codingshuttle.distributed_lovable.common_lib.security;

import com.codingshuttle.distributed_lovable.common_lib.dto.UserDto;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;

@Slf4j
@Component
//@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class AuthUtil {

    @Value("${jwt.secret-key}")
    private String jwtSecretKey;

//    public AuthUtil(@Value("${jwt.secret-key}") String jwtSecretKey) {
//        this.jwtSecretKey = jwtSecretKey;
//
//        if (jwtSecretKey == null || jwtSecretKey.isBlank()) {
//            throw new IllegalArgumentException("jwt.secret-key must be configured and non-empty");
//        }
//        if (jwtSecretKey.getBytes(StandardCharsets.UTF_8).length < 32) {
//            throw new IllegalArgumentException("jwt.secret-key must be at least 32 characters long (256 bits)");
//        }
//    }

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(JwtUserPrincipal user) {
        return Jwts.builder()
                .subject(user.username())
                .claim("name", user.name())
                .claim("userId", user.userId())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() +  1000*60*120))
                .signWith(getSecretKey())
                .compact();
    }

    public JwtUserPrincipal verifyAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long userId = ((Number) claims.get("userId")).longValue();
        String username = claims.getSubject();
        String name = claims.get("name", String.class);
        return new JwtUserPrincipal(userId, name, username, null, new ArrayList<>());
    }

    public Long getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof JwtUserPrincipal userPrincipal)) {
            throw new AuthenticationCredentialsNotFoundException("No JWT Found");
        }
        return userPrincipal.userId();
    }
}
