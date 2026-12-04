package com.wzc.xiaoan.studyByTimer.service.impl;

import com.wzc.xiaoan.entity.XiaoAnUser;
import com.wzc.xiaoan.security.CurrentUser;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentStudyUser {
    public Long id(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new BadCredentialsException("Authentication required");
        }
        if (auth.getPrincipal() instanceof CurrentUser user) {
            return user.id();
        }
        // HTTP Basic still uses the user entity as its principal.
        if (auth.getPrincipal() instanceof XiaoAnUser user) {
            return user.getId();
        }
        throw new BadCredentialsException("Unsupported identity");
    }
}
