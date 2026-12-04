package com.wzc.xiaoan.auth.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record LoginRequestDto(@NotBlank @Size(max = 255) String username,
                              @NotBlank @Size(max = 72) String password) {}
