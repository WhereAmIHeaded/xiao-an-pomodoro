package com.wzc.xiaoan.auth.dto;
public record LoginResponseDto(String message, UserDto user, String jwtToken) {}
