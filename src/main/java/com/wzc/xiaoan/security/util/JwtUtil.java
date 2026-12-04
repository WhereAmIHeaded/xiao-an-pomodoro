package com.wzc.xiaoan.security.util;

import com.wzc.xiaoan.entity.XiaoAnUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.stream.Collectors;

@Component
public class JwtUtil {
    private final SecretKey secretKey;

    public JwtUtil(Environment env) {
        secretKey = Keys.hmacShaKeyFor(env.getRequiredProperty("JWT_SECRET")
                .getBytes(StandardCharsets.UTF_8));
    }

    public String generateJwtToken(Authentication authentication) {
        XiaoAnUser user = (XiaoAnUser) authentication.getPrincipal();
        return Jwts.builder().issuer("Xiao An").subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("roles", authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority).collect(Collectors.joining(",")))
                .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 86_400_000L))
                .signWith(secretKey).compact();
    }

    public Claims validateToken(String token) {
        return Jwts.parser().verifyWith(secretKey).requireIssuer("Xiao An")
                .build().parseSignedClaims(token).getPayload();
    }
}
