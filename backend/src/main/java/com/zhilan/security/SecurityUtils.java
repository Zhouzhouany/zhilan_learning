package com.zhilan.security;

import com.zhilan.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static AuthUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw new BizException(401, "请先登录");
        }
        return user;
    }

    public static Long userId() {
        return current().id();
    }

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(current().role());
    }
}