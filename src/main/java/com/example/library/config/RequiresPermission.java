package com.example.library.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom annotation for permission-based access control.
 * Usage: @RequiresPermission(Permission.VIEW_DASHBOARD)
 * 
 * Note: Due to SpEL limitations, use @PreAuthorize directly for now:
 * @PreAuthorize("@customPermissionEvaluator.hasPermissionByName('VIEW_DASHBOARD', 'PERMISSION')")
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {
    String value();
}
