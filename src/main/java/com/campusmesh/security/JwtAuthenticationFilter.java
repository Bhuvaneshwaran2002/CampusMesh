package com.campusmesh.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final org.springframework.beans.factory.ObjectProvider<com.campusmesh.repository.UserRepository> users;
    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService, org.springframework.beans.factory.ObjectProvider<com.campusmesh.repository.UserRepository> users) {
        this.users=users;
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        if(request.getQueryString()!=null && !request.getMethod().equals("GET") &&
                (request.getServletPath().startsWith("/api/users") || request.getServletPath().equals("/api/me/password"))){
            response.setStatus(400);
            return;
        }
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        var identity=jwtService.verify(token);
        if (identity!=null
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            String username =
                    identity.username();
            String role =
                    identity.role();

            if (role == null || role.isBlank() || !users.getObject().current(username,role,identity.version())) {
                filterChain.doFilter(request, response);
                return;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(
                                            "ROLE_" + role
                                    )
                            )
                    );

            SecurityContextHolder
                    .getContext()
                    .setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
