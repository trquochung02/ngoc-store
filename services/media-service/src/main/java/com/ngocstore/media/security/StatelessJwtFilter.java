package com.ngocstore.media.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Stateless JWT authenticator for Media Microservice.
 * Reads username/role/userId directly from signed HS256 JWT claims and optionally verifies
 * Redis revocation key (ngoc:user:revoked:{userId}) for instant cross-service account lockout.
 */
@Component
@Slf4j
public class StatelessJwtFilter extends OncePerRequestFilter {

    private static final String USER_REVOKED_PREFIX = "ngoc:user:revoked:";

    private final JwtVerifier jwtVerifier;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    public StatelessJwtFilter(
            JwtVerifier jwtVerifier,
            @Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.jwtVerifier = jwtVerifier;
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            String token = bearer.substring(7);
            Claims claims = jwtVerifier.parseAndValidate(token);
            if (claims != null) {
                String username = claims.getSubject();
                String role = claims.get("role", String.class);
                Object userIdObj = claims.get("userId");

                if (StringUtils.hasText(username) && StringUtils.hasText(role) && !isUserRevoked(userIdObj)) {
                    var auth = new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isUserRevoked(Object userIdObj) {
        if (!redisEnabled || redisTemplate == null || userIdObj == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(USER_REVOKED_PREFIX + userIdObj));
        } catch (Exception e) {
            log.warn("Redis revocation check unavailable, failing open: {}", e.getMessage());
            return false;
        }
    }
}
