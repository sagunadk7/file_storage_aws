package com.sagun.file_storage_aws.utils;

import com.sagun.file_storage_aws.principal.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
@Getter
public class JwtUtils {

    private final String secret;
    private final Long expiration;
    private final SecretKey key;

    public JwtUtils(
            @Value("${jwt.secret.key}")
            String secret,
            @Value("${jwt.access-token.expiration}")
            Long expiration
    ){
        this.secret=secret;
        this.expiration=expiration;
        this.key= Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

    }

    public String generateToken(String username){
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis()+expiration))
                .signWith(key)
                .compact();
    }

    public Claims extractClaims(String token){
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsername(String token){
        return extractClaims(token).getSubject();
    }

    public boolean isTokenExpired(String token){
        return extractClaims(token).getExpiration().before(new Date());
    }

    public boolean isValidToken(UserPrincipal principal, String username, String token){
        return principal.getUsername().equals(username) && !isTokenExpired(token);
    }

}
