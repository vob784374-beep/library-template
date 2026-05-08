package com.example.library.config;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.Serializable;

@Component
public class CustomPermissionEvaluator implements PermissionEvaluator {

    @Autowired
    private UserService userService;

    @Override
    public boolean hasPermission(Authentication authentication, Object targetDomainObject, Object permission) {
        if (authentication == null || permission == null) {
            return false;
        }
        
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user == null || user.getRoles() == null) {
            return false;
        }
        
        // Check if user has MASTER role - has full access
        for (Role role : user.getRoles()) {
            if ("MASTER".equals(role.getName())) {
                return true;
            }
        }
        
        // Check if user has ADMIN role - has most permissions except management
        boolean isAdmin = false;
        for (Role role : user.getRoles()) {
            if ("ADMIN".equals(role.getName())) {
                isAdmin = true;
                break;
            }
        }
        
        // Check if user has MANAGER role
        boolean isManager = false;
        for (Role role : user.getRoles()) {
            if ("MANAGER".equals(role.getName())) {
                isManager = true;
                break;
            }
        }
        
        // Convert permission string to Permission enum
        Permission requiredPermission;
        if (permission instanceof String) {
            try {
                requiredPermission = Permission.valueOf((String) permission);
            } catch (IllegalArgumentException e) {
                return false;
            }
        } else if (permission instanceof Permission) {
            requiredPermission = (Permission) permission;
        } else {
            return false;
        }
        
        // Check if user's roles have the required permission
        for (Role role : user.getRoles()) {
            if (role.getPermissions() != null) {
                for (Permission perm : role.getPermissions()) {
                    if (perm == requiredPermission) {
                        return true;
                    }
                }
            }
        }
        
        // Admin/Manager override for some permissions based on role hierarchy
        if (isAdmin) {
            // Admin can access EDIT and DELETE for most resources
            return hasAdminOverride(requiredPermission);
        }
        
        if (isManager) {
            // Manager can access VIEW_REPORTS and VIEW_ANALYTICS
            return hasManagerOverride(requiredPermission);
        }
        
        return false;
    }

    @Override
    public boolean hasPermission(Authentication authentication, Serializable targetId, String targetType, Object permission) {
        if (authentication == null || permission == null || targetType == null) {
            return false;
        }
        
        // Map resource type and action to Permission enum
        Permission requiredPermission = mapToPermission(targetType, permission.toString());
        if (requiredPermission == null) {
            return false;
        }
        
        return hasPermission(authentication, targetId, requiredPermission);
    }
    
    private boolean hasAdminOverride(Permission permission) {
        // Admin has EDIT and DELETE permissions for most resources
        switch (permission) {
            case EDIT_BOOKS:
            case DELETE_BOOKS:
            case EDIT_READERS:
            case DELETE_READERS:
            case EDIT_BORROWS:
            case DELETE_BORROWS:
            case EDIT_CATEGORIES:
            case DELETE_CATEGORIES:
            case VIEW_REPORTS:
            case VIEW_ANALYTICS:
                return true;
            default:
                return false;
        }
    }
    
    private boolean hasManagerOverride(Permission permission) {
        // Manager has VIEW_REPORTS and VIEW_ANALYTICS
        switch (permission) {
            case VIEW_REPORTS:
            case VIEW_ANALYTICS:
                return true;
            default:
                return false;
        }
    }
    
    private Permission mapToPermission(String resourceType, String action) {
        String permissionName = action.toUpperCase() + "_" + resourceType.toUpperCase();
        try {
            return Permission.valueOf(permissionName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
    
    /**
     * Public method for @RequiresPermission annotation SpEL expression.
     * Usage: @RequiresPermission(Permission.VIEW_DASHBOARD)
     */
    public boolean hasPermissionByName(String permissionName, String type) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || permissionName == null) {
            return false;
        }
        return hasPermission(authentication, null, permissionName);
    }
}
