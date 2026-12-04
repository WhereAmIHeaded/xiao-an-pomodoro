package com.wzc.xiaoan.security.filter;

import com.wzc.xiaoan.security.CurrentUser;
import com.wzc.xiaoan.security.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPatternParser;
import org.springframework.http.server.PathContainer;
import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
public class JwtTokenValidationFilter extends OncePerRequestFilter {
    private final List<String> publicPaths;
    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            try {
                var claims = jwtUtil.validateToken(header.substring(7));
                Long userId = claims.get("userId", Long.class);
                if (userId == null || userId <= 0) {
                    throw new IllegalArgumentException("Invalid user ID");
                }
                var principal = new CurrentUser(userId, claims.getSubject());
                var authentication = new UsernamePasswordAuthenticationToken(principal, null,
                        AuthorityUtils.commaSeparatedStringToAuthorityList(claims.get("roles", String.class)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"message\":\"Invalid or expired token\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = PathContainer.parsePath(request.getRequestURI().substring(request.getContextPath().length()));
        return publicPaths.stream().anyMatch(pattern -> PathPatternParser.defaultInstance.parse(pattern).matches(path));
    }
}
