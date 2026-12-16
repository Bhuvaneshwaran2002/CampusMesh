package com.campusmesh.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMillis;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms:86400000}") long expirationMillis) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("app.jwt.secret must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationMillis;
    }

    public String generateToken(
            String username,
            String role) {

        return generateToken(username, role, 0);
    }
    public String generateToken(String username,String role,int version) {
        return Jwts.builder().claim("version",version)
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + expirationMillis)
                )
                .signWith(key)
                .compact();
    }
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public String extractRole(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("role", String.class);
    }

    public Integer version(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().get("version",Integer.class);
    }
    public record Identity(String username,String role,int version){}
    public Identity verify(String token){
        try {
            var claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            var version=claims.get("version",Integer.class);
            var role=claims.get("role",String.class);
            if(version==null || claims.getExpiration()==null || claims.getSubject()==null ||
               role==null || !java.util.Set.of("STUDENT","FACULTY","ADMIN").contains(role)) return null;
            return new Identity(claims.getSubject(),role,version);
        } catch(io.jsonwebtoken.JwtException | IllegalArgumentException invalid){
            return null;
        }
    }

    public boolean isTokenValid(String token) {
        return verify(token)!=null;
    }
}
