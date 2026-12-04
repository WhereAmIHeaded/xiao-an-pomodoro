package com.wzc.xiaoan.security;

/** Identity restored from a verified JWT. */
public record CurrentUser(Long id, String email) {
}
