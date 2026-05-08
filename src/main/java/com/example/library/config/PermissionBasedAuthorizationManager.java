package com.example.library.config;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.repository.UserRepository;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Centralized permission-based authorization manager.
 * All permission checks are defined here - single source of truth.
 */
@Component
public class PermissionBasedAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    @Autowired
    private UserService userService;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        String requestURI = context.getRequest().getRequestURI();
        String method = context.getRequest().getMethod();
        
        // Extract permission required for this request
        Permission requiredPermission = getRequiredPermission(requestURI, method);
        
        if (requiredPermission == null) {
            // No specific permission required - allow authenticated users
            return new AuthorizationDecision(true);
        }
        
        // Check if user has the required permission
        boolean hasPermission = hasPermission(authentication.get(), requiredPermission);
        
        return new AuthorizationDecision(hasPermission);
    }
    
    private Permission getRequiredPermission(String requestURI, String method) {
        // Dashboard
        if (requestURI.matches("/admin/dashboard")) {
            return Permission.VIEW_DASHBOARD;
        }
        
        // Books
        if (requestURI.matches("/admin/books/?$") && "GET".equals(method)) {
            return Permission.VIEW_BOOKS;
        }
        if (requestURI.matches("/admin/books/view/.*") && "GET".equals(method)) {
            return Permission.VIEW_BOOKS;
        }
        if (requestURI.matches("/admin/books/new") && "GET".equals(method)) {
            return Permission.EDIT_BOOKS;
        }
        if (requestURI.matches("/admin/books/edit/.*") && "GET".equals(method)) {
            return Permission.EDIT_BOOKS;
        }
        if (requestURI.matches("/admin/books") && "POST".equals(method)) {
            return Permission.EDIT_BOOKS;
        }
        if (requestURI.matches("/admin/books/edit/.*") && "POST".equals(method)) {
            return Permission.EDIT_BOOKS;
        }
        if (requestURI.matches("/admin/books/delete/.*")) {
            return Permission.DELETE_BOOKS;
        }
        
        // Readers
        if (requestURI.matches("/admin/readers/?$") && "GET".equals(method)) {
            return Permission.VIEW_READERS;
        }
        if (requestURI.matches("/admin/readers/view/.*") && "GET".equals(method)) {
            return Permission.VIEW_READERS;
        }
        if (requestURI.matches("/admin/readers/new") && "GET".equals(method)) {
            return Permission.EDIT_READERS;
        }
        if (requestURI.matches("/admin/readers/edit/.*") && "GET".equals(method)) {
            return Permission.EDIT_READERS;
        }
        if (requestURI.matches("/admin/readers") && "POST".equals(method)) {
            return Permission.EDIT_READERS;
        }
        if (requestURI.matches("/admin/readers/edit/.*") && "POST".equals(method)) {
            return Permission.EDIT_READERS;
        }
        if (requestURI.matches("/admin/readers/delete/.*")) {
            return Permission.DELETE_READERS;
        }
        
        // Borrows
        if (requestURI.matches("/admin/borrows/?$") && "GET".equals(method)) {
            return Permission.VIEW_BORROWS;
        }
        if (requestURI.matches("/admin/borrows/view/.*") && "GET".equals(method)) {
            return Permission.VIEW_BORROWS;
        }
        if (requestURI.matches("/admin/borrows/new") && "GET".equals(method)) {
            return Permission.EDIT_BORROWS;
        }
        if (requestURI.matches("/admin/borrows/edit/.*") && "GET".equals(method)) {
            return Permission.EDIT_BORROWS;
        }
        if (requestURI.matches("/admin/borrows") && "POST".equals(method)) {
            return Permission.EDIT_BORROWS;
        }
        if (requestURI.matches("/admin/borrows/edit/.*") && "POST".equals(method)) {
            return Permission.EDIT_BORROWS;
        }
        if (requestURI.matches("/admin/borrows/delete/.*")) {
            return Permission.DELETE_BORROWS;
        }
        
        // Categories
        if (requestURI.matches("/admin/categories/?$") && "GET".equals(method)) {
            return Permission.VIEW_CATEGORIES;
        }
        if (requestURI.matches("/admin/categories/new") && "GET".equals(method)) {
            return Permission.EDIT_CATEGORIES;
        }
        if (requestURI.matches("/admin/categories/edit/.*") && "GET".equals(method)) {
            return Permission.EDIT_CATEGORIES;
        }
        if (requestURI.matches("/admin/categories") && "POST".equals(method)) {
            return Permission.EDIT_CATEGORIES;
        }
        if (requestURI.matches("/admin/categories/edit/.*") && "POST".equals(method)) {
            return Permission.EDIT_CATEGORIES;
        }
        if (requestURI.matches("/admin/categories/delete/.*")) {
            return Permission.DELETE_CATEGORIES;
        }
        
        // Tickets
        if (requestURI.matches("/admin/tickets/?$") && "GET".equals(method)) {
            return Permission.VIEW_TICKETS;
        }
        if (requestURI.matches("/admin/tickets/detail/.*") && "GET".equals(method)) {
            return Permission.VIEW_TICKETS;
        }
        
        // Reports
        if (requestURI.matches("/admin/reports/?$") && "GET".equals(method)) {
            return Permission.VIEW_REPORTS;
        }
        
        // Report Management
        if (requestURI.matches("/admin/report-management/?$") && "GET".equals(method)) {
            return Permission.VIEW_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/new") && "GET".equals(method)) {
            return Permission.CREATE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/create") && "POST".equals(method)) {
            return Permission.CREATE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/export") && "POST".equals(method)) {
            return Permission.CREATE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/delete/.*") && "POST".equals(method)) {
            return Permission.MANAGE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/share/.*") && "POST".equals(method)) {
            return Permission.MANAGE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/archive/.*") && "POST".equals(method)) {
            return Permission.MANAGE_REPORTS;
        }
        if (requestURI.matches("/admin/report-management/view/.*") && "GET".equals(method)) {
            return Permission.VIEW_REPORTS;
        }
        
        // Analytics
        if (requestURI.matches("/admin/analytics/?$") && "GET".equals(method)) {
            return Permission.VIEW_ANALYTICS;
        }
        
        // Management routes - require MANAGE_USERS or MANAGE_ROLES
        if (requestURI.startsWith("/admin/management/")) {
            return Permission.MANAGE_USERS;
        }
        
        return null; // No specific permission required
    }
    
    private boolean hasPermission(Authentication authentication, Permission requiredPermission) {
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
                    if (perm == requiredPermission) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
}
