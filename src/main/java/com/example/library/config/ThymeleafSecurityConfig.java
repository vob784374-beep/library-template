package com.example.library.config;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.thymeleaf.extras.springsecurity5.dialect.SpringSecurityDialect;

import java.util.HashSet;
import java.util.Set;

/**
 * Configuration for Thymeleaf Security integration.
 * Exposes user permissions to all templates for conditional UI rendering.
 */
@Configuration
public class ThymeleafSecurityConfig {

    @Autowired
    private UserService userService;

    @Bean
    public SpringSecurityDialect springSecurityDialect() {
        return new SpringSecurityDialect();
    }

    /**
     * Exposes a method to check if current user has a specific permission.
     * Usage in Thymeleaf: ${@securityService.hasPermission('EDIT_BOOKS')}
     */
    @Bean("securityService")
    public SecurityService securityService() {
        return new SecurityService(userService);
    }

    public static class SecurityService {
        private final UserService userService;

        public SecurityService(UserService userService) {
            this.userService = userService;
        }

        public boolean hasPermission(String permissionName) {
            try {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication == null || !authentication.isAuthenticated()) {
                    return false;
                }

                String username = authentication.getName();
                User user = userService.findByUsername(username);

                if (user == null || user.getRoles() == null) {
                    return false;
                }

                // Check if user has MASTER role - full access
                for (Role role : user.getRoles()) {
                    if ("MASTER".equals(role.getName())) {
                        return true;
                    }
                }

                // Check if user's roles have the required permission
                for (Role role : user.getRoles()) {
                    if (role.getPermissions() != null) {
                        for (Permission perm : role.getPermissions()) {
                            if (perm.name().equals(permissionName)) {
                                return true;
                            }
                        }
                    }
                }

                return false;
            } catch (Exception e) {
                return false;
            }
        }

        public Set<String> getPermissions() {
            Set<String> permissions = new HashSet<>();
            try {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication == null || !authentication.isAuthenticated()) {
                    return permissions;
                }

                String username = authentication.getName();
                User user = userService.findByUsername(username);

                if (user == null || user.getRoles() == null) {
                    return permissions;
                }

                // Check if user has MASTER role - all permissions
                for (Role role : user.getRoles()) {
                    if ("MASTER".equals(role.getName())) {
                        for (Permission perm : Permission.values()) {
                            permissions.add(perm.name());
                        }
                        return permissions;
                    }
                }

                // Collect all permissions from user's roles
                for (Role role : user.getRoles()) {
                    if (role.getPermissions() != null) {
                        for (Permission perm : role.getPermissions()) {
                            permissions.add(perm.name());
                        }
                    }
                }

            } catch (Exception e) {
                // Return empty set on error
            }
            return permissions;
        }

        public boolean hasRole(String roleName) {
            try {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication == null || !authentication.isAuthenticated()) {
                    return false;
                }
                return authentication.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + roleName) ||
                                       a.getAuthority().equals(roleName));
            } catch (Exception e) {
                return false;
            }
        }
    }
}
