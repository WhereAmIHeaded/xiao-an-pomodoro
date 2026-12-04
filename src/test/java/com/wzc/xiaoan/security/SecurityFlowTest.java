package com.wzc.xiaoan.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wzc.xiaoan.auth.AuthController;
import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.auth.service.AuthService;
import com.wzc.xiaoan.entity.XiaoAnUser;
import com.wzc.xiaoan.security.util.JwtUtil;
import com.wzc.xiaoan.tool.config.web.WebConfig;
import com.wzc.xiaoan.tool.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = SecurityFlowTest.Config.class)
class SecurityFlowTest {
    @Configuration
    @EnableWebMvc
    @Import({XiaoAnSecurityConfig.class, PathsConfig.class, WebConfig.class,
            AuthController.class, AuthService.class, GlobalExceptionHandler.class, CsrfController.class, XiaoAnlUsernamePwdAuthenticationProvider.class, Probe.class,
            com.wzc.xiaoan.studyByTimer.controller.StudyByTimerController.class,
            com.wzc.xiaoan.studyByTimer.service.impl.CurrentStudyUser.class})
    static class Config {
        @Bean XiaoAnUserRepository userRepository() { return mock(XiaoAnUserRepository.class); }
        @Bean com.wzc.xiaoan.studyByTimer.service.impl.StudyByTimerServiceImpl timer() { return mock(com.wzc.xiaoan.studyByTimer.service.impl.StudyByTimerServiceImpl.class, withSettings().mockMaker(org.mockito.MockMakers.SUBCLASS)); }
        @Bean JwtUtil jwtUtil() { return new JwtUtil(new MockEnvironment()
                .withProperty("JWT_SECRET", "0123456789012345678901234567890123456789012345678901234567890123")); }
        @Bean @Primary CompromisedPasswordChecker testChecker() {
            return password -> new CompromisedPasswordDecision(false);
        }
    }
    @RestController
    @RequestMapping(value = "/probe", version = "1.0")
    static class Probe {
        @GetMapping String get() { return "ok"; }
    }
    @Autowired WebApplicationContext context;
    @Autowired XiaoAnUserRepository repository;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtUtil jwtUtil;
    MockMvc mvc;
    XiaoAnUser user;

    @BeforeEach void setup() {
        reset(repository);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        user = new XiaoAnUser(); user.setId(1L); user.setName("Test");
        user.setEmail("test@example.com"); user.setPasswordHash(encoder.encode("GoodPassword123!"));
        when(repository.findByEmailIgnoreCase("test@example.com")).thenReturn(Optional.of(user));
    }
    private RequestPostProcessor csrf() throws Exception {
        var cookie = mvc.perform(get("/api/1/csrf-token/public"))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("XSRF-TOKEN");
        return request -> {
            request.setCookies(cookie);
            request.addHeader("X-XSRF-TOKEN", cookie.getValue());
            return request;
        };
    }

    @Autowired com.wzc.xiaoan.studyByTimer.service.impl.StudyByTimerServiceImpl timer;
    @Test void timerValidationAndBothAuthenticatedIdentities() throws Exception {
        reset(timer);
        var response = new com.wzc.xiaoan.dto.SessionResponse(7L,"RUNNING",java.time.LocalDate.of(2026,11,12),
                java.time.Instant.parse("2026-11-12T12:00:00Z"),null,null,0,0,null,null,null);
        when(timer.get(1L,7L)).thenReturn(response);
        mvc.perform(get("/api/1/study/sessions/7").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic("test@example.com","GoodPassword123!")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7)).andExpect(jsonPath("$.passwordHash").doesNotExist());
        String token=jwtUtil.generateJwtToken(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(user,null,java.util.List.of()));
        mvc.perform(get("/api/1/study/sessions/7").header("Authorization","Bearer "+token)).andExpect(status().isOk());
        mvc.perform(post("/api/1/study/sessions").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"taskId\":0}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/1/study/sessions/7/metadata").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"studyStatus\":\"RUNNING\"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/1/study/sessions/7/metadata").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"startingTime\":\"2026-11-12T12:00:00Z\"}")).andExpect(status().isBadRequest());
        when(timer.get(1L,7L)).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        mvc.perform(get("/api/1/study/sessions/7").header("Authorization","Bearer "+token)).andExpect(status().isNotFound());
        when(timer.save(any(),any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT));
        mvc.perform(post("/api/1/study/sessions").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"submissionId\":\"a5d844b7-1d44-4c78-9368-6e238517400a\",\"studyDate\":\"2026-12-01\",\"studyMillis\":1000,\"tasks\":[]}")).andExpect(status().isConflict());
    }
    @Test void sessionEditingRoutesValidateNestedTasksAndRequireCsrf() throws Exception {
        reset(timer);
        String token=jwtUtil.generateJwtToken(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(user,null,java.util.List.of()));
        mvc.perform(patch("/api/1/study/sessions/7").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"studyMillis\":0,\"tasks\":[]}"))
                .andExpect(status().isOk());
        verify(timer).updateSession(eq(1L),eq(7L),any());
        mvc.perform(patch("/api/1/study/sessions/7").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"tasks\":[{\"taskId\":0,\"studyMillis\":0}]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/1/study/sessions/7").with(csrf()).header("Authorization","Bearer "+token)
                .contentType("application/json").content("{\"userId\":2}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/1/study/sessions/7").header("Authorization","Bearer "+token)
                .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/1/study/sessions/7").with(csrf()).header("Authorization","Bearer "+token))
                .andExpect(status().isNoContent());
        verify(timer).deleteSession(1L,7L);
    }
    @Test void jwtUsesSignedUserIdWithoutLookingUpEmail() throws Exception {
        reset(timer);
        user.setId(42L);
        String token = jwtUtil.generateJwtToken(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        user, null, java.util.List.of()));

        mvc.perform(get("/api/1/study/sessions/7")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(timer).get(42L,7L);
        verify(repository, never()).findByEmailIgnoreCase(anyString());
    }

    @Test void signedJwtWithoutValidUserIdIsUnauthorized() throws Exception {
        var key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                "0123456789012345678901234567890123456789012345678901234567890123"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        for (Long id : java.util.Arrays.asList(null, 0L, -1L)) {
            var builder = io.jsonwebtoken.Jwts.builder().issuer("Xiao An")
                    .subject("test@example.com").claim("roles", "ROLE_USER")
                    .expiration(new java.util.Date(System.currentTimeMillis() + 60_000));
            if (id != null) builder.claim("userId", id);
            String token = builder.signWith(key).compact();
            mvc.perform(get("/api/1/study/sessions/7")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test void csrfEndpointIssuesCookie() throws Exception {
        var response = mvc.perform(get("/api/1/csrf-token/public")).andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN")).andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse();
        var cookie = response.getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/1/auth/login/public").cookie(cookie)
                .header("X-XSRF-TOKEN", cookie.getValue()).contentType("application/json")
                .content("{\"username\":\"test@example.com\",\"password\":\"GoodPassword123!\"}"))
                .andExpect(status().isOk());
    }
    @Test void registrationHashesPasswordAndInitializesStudyTime() throws Exception {
        mvc.perform(post("/api/1/auth/register/public").with(csrf()).contentType("application/json")
                .content("{\"name\":\"Test\",\"email\":\"test@example.com\",\"password\":\"GoodPassword123!\"}"))
                .andExpect(status().isCreated());
        var captor = ArgumentCaptor.forClass(XiaoAnUser.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(encoder.matches("GoodPassword123!", captor.getValue().getPasswordHash())).isTrue();
        assertThat(captor.getValue().getTotalStudyTime()).isZero();
    }
    @Test void duplicateEmailIsConflict() throws Exception {
        when(repository.existsByEmailIgnoreCase("test@example.com")).thenReturn(true);
        mvc.perform(post("/api/1/auth/register/public").with(csrf()).contentType("application/json")
                .content("{\"name\":\"Test\",\"email\":\"test@example.com\",\"password\":\"GoodPassword123!\"}"))
                .andExpect(status().isConflict());
        verify(repository, never()).saveAndFlush(any());
    }
    @Test void duplicateMobileIsConflict() throws Exception {
        when(repository.existsByMobileNumber("2015550123")).thenReturn(true);
        mvc.perform(post("/api/1/auth/register/public").with(csrf()).contentType("application/json")
                .content("""
                        {"name":"Test","email":"new@example.com","password":"GoodPassword123!",
                         "mobileNumber":" 2015550123 "}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mobileNumber").value("Mobile number is already registered"));
        verify(repository, never()).saveAndFlush(any());
    }
    @Test void concurrentDuplicateMobileIsConflict() throws Exception {
        when(repository.existsByMobileNumber("2015550123")).thenReturn(false, true);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));
        mvc.perform(post("/api/1/auth/register/public").with(csrf()).contentType("application/json")
                .content("""
                        {"name":"Test","email":"new@example.com","password":"GoodPassword123!",
                         "mobileNumber":"2015550123"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mobileNumber").value("Mobile number is already registered"));
    }
    @Test void blankMobileIsSavedAsNull() throws Exception {
        mvc.perform(post("/api/1/auth/register/public").with(csrf()).contentType("application/json")
                .content("""
                        {"name":"Test","email":"new@example.com","password":"GoodPassword123!",
                         "mobileNumber":"   "}
                        """))
                .andExpect(status().isCreated());
        verify(repository).saveAndFlush(argThat(saved -> saved.getMobileNumber() == null));
        verify(repository, never()).existsByMobileNumber(any());
    }
    @Test void loginProducesUsableJwt() throws Exception {
        String body = mvc.perform(post("/api/1/auth/login/public").with(csrf()).contentType("application/json")
                .content("{\"username\":\"test@example.com\",\"password\":\"GoodPassword123!\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String token = new ObjectMapper().readTree(body).get("jwtToken").asText();
        assertThat(jwtUtil.validateToken(token).getSubject()).isEqualTo("test@example.com");
        mvc.perform(get("/api/1/probe").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }
    @Test void wrongPasswordIsUnauthorized() throws Exception {
        mvc.perform(post("/api/1/auth/login/public").with(csrf()).contentType("application/json")
                .content("{\"username\":\"test@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }
    @Test void missingCsrfIsForbidden() throws Exception {
        mvc.perform(post("/api/1/auth/login/public").contentType("application/json")
                .content("{\"username\":\"test@example.com\",\"password\":\"GoodPassword123!\"}"))
                .andExpect(status().isForbidden());
    }
    @Test void anonymousAndInvalidBearerAreUnauthorized() throws Exception {
        mvc.perform(get("/api/1/probe")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/1/probe").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
}
