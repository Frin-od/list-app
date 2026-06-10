package com.example.crm.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public class UserContext {

    public static final String SUPER_ADMIN_USERNAME = "manager";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_USER = "user";
    public static final String ROLE_SPECIALIST = "specialist";

    public static Optional<String> getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof String) {
            return Optional.of((String) authentication.getPrincipal());
        }
        return Optional.empty();
    }

    public static Optional<String> getCurrentUserRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities() != null) {
            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String role = authority.getAuthority();
                if (role.startsWith("ROLE_")) {
                    return Optional.of(role.substring(5));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * 从 JWT role claim 判断是否为管理员。
     * <p>
     * 仅以角色为准（role == "admin"），不再叠加 username 匹配。
     * 原因：username 是登录凭证，不应参与权限判断；
     * 业务上"管理员"是一个角色概念，与"叫什么名字"无关。
     * </p>
     */
    public static boolean isAdmin() {
        return getCurrentUserRole()
                .map(ROLE_ADMIN::equals)
                .orElse(false);
    }

    public static boolean isCurrentUser(Long userId) {
        return getCurrentUsername().isPresent();
    }

    public static String getRole() {
        return getCurrentUserRole().orElse(ROLE_USER);
    }
}