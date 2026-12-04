package com.wzc.xiaoan.auth.service;

import com.wzc.xiaoan.auth.dto.LoginRequestDto;
import com.wzc.xiaoan.auth.dto.LoginResponseDto;
import com.wzc.xiaoan.auth.dto.RegisterRequestDto;
import com.wzc.xiaoan.auth.dto.UserDto;
import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.entity.XiaoAnUser;
import com.wzc.xiaoan.security.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final XiaoAnUserRepository userRepository;
    private final CompromisedPasswordChecker compromisedPasswordChecker;

    public LoginResponseDto login(LoginRequestDto request) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username().strip(), request.password()));
        return new LoginResponseDto("OK", UserDto.from((XiaoAnUser) authentication.getPrincipal()),
                jwtUtil.generateJwtToken(authentication));
    }

    /** Returns field errors, or an empty map after successful registration. */
    public Map<String, String> register(RegisterRequestDto request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return Map.of("password", "Password must be at most 72 UTF-8 bytes");
        }
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return Map.of("email", "Email is already registered");
        }
        String mobileNumber = request.mobileNumber() == null ? null : request.mobileNumber().strip();
        if (mobileNumber != null && mobileNumber.isEmpty()) {
            mobileNumber = null;
        }
        if (mobileNumber != null && userRepository.existsByMobileNumber(mobileNumber)) {
            return Map.of("mobileNumber", "Mobile number is already registered");
        }
        if (compromisedPasswordChecker.check(request.password()).isCompromised()) {
            return Map.of("password", "Choose a stronger password");
        }
        XiaoAnUser user = new XiaoAnUser();
        user.setName(request.name().strip());
        user.setEmail(email);
        user.setMobileNumber(mobileNumber);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setTotalStudyTime(0L);
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            if (userRepository.existsByEmailIgnoreCase(email)) {
                return Map.of("email", "Email is already registered");
            }
            if (mobileNumber != null && userRepository.existsByMobileNumber(mobileNumber)) {
                return Map.of("mobileNumber", "Mobile number is already registered");
            }
            throw ex;
        }
        return Map.of();
    }
}
