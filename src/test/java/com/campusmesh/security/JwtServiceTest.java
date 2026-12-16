package com.campusmesh.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void generateTokenShouldCreateValidToken() {

        JwtService jwtService = new JwtService(java.util.UUID.randomUUID().toString(),60000);

        String token =
                jwtService.generateToken(
                        "student1",
                        "STUDENT"
                );

        assertNotNull(token);
        assertFalse(token.isBlank());
    }
    @Test
    void generatedTokenShouldContainCorrectUsernameAndRole() {

        JwtService jwtService = new JwtService(java.util.UUID.randomUUID().toString(),60000);

        String token =
                jwtService.generateToken(
                        "student1",
                        "STUDENT"
                );

        String username =
                jwtService.extractUsername(token);

        String role =
                jwtService.extractRole(token);

        assertEquals("student1", username);
        assertEquals("STUDENT", role);
    }

    @Test
    void expiredAndMalformedTokensAreRejected(){
        var jwt=new JwtService(java.util.UUID.randomUUID().toString(),-10000);
        assertFalse(jwt.isTokenValid(jwt.generateToken("student","STUDENT")));
        assertFalse(jwt.isTokenValid("invalid"));
    }
}
