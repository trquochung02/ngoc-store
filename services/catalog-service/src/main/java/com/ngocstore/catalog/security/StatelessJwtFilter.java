package com.ngocstore.catalog.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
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

@Component
@Slf4j
public class StatelessJwtFilter extends OncePerRequestFilter {

    private static final String USER_REVOKED_PREFIX = "ngoc:user:revoked:";

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    private final StringRedisTemplate redisTemplate;

    public StatelessJwtFilter(@Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            try {
                Claims claims = Jwts.parser()
                        .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)))
                        .build()
                        .parseSignedClaims(bearer.substring(7))
                        .getPayload();
                String username = claims.getSubject();
                String role = claims.get("role", String.class);
                Number userIdNum = claims.get("userId", Number.class);
                Long userId = userIdNum != null ? userIdNum.longValue() : null;

                if (StringUtils.hasText(username) && StringUtils.hasText(role) && !isUserRevoked(userId)) {
                    UserPrincipal principal = new UserPrincipal(userId, username, role.toUpperCase());
                    var auth = new UsernamePasswordAuthenticationToken(
                            principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isUserRevoked(Long userId) {
        if (!redisEnabled || redisTemplate == null || userId == null) return false;
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(USER_REVOKED_PREFIX + userId));
        } catch (Exception e) {
            log.warn("Redis revocation check unavailable: {}", e.getMessage());
            return false;
        }
    }
}
