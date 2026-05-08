package com.example.library.controller;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.service.ActiveUserService;
import com.example.library.service.RoleService;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin/management/roles")
public class RoleManagementController {

    private final RoleService roleService;
    private final UserService userService;
    private final ActiveUserService activeUserService;

    @Autowired
    public RoleManagementController(RoleService roleService, UserService userService, 
                                     ActiveUserService activeUserService) {
        this.roleService = roleService;
        this.userService = userService;
        this.activeUserService = activeUserService;
    }

    @GetMapping
    public String listRoles(Model model) {
        model.addAttribute("roles", roleService.getAllRoles());
        model.addAttribute("permissions", Arrays.asList(Permission.values()));
        return "admin/roles";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        Role role = new Role();
        model.addAttribute("role", role);
        model.addAttribute("permissions", Arrays.asList(Permission.values()));
        return "admin/role-form";
    }

    @PostMapping("/save")
    public String saveRole(@RequestParam String name,
                           @RequestParam(required = false) Set<String> permissionNames,
                           RedirectAttributes redirectAttributes) {
        
        if (roleService.findByName(name) != null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Role name already exists");
            return "redirect:/admin/management/roles/new";
        }
        
        Role role = new Role(name);
        
        if (permissionNames != null && !permissionNames.isEmpty()) {
            Set<Permission> permissions = new HashSet<>();
            for (String permName : permissionNames) {
                try {
                    Permission permission = Permission.valueOf(permName);
                    permissions.add(permission);
                } catch (IllegalArgumentException e) {
                    // Invalid permission name, skip
                }
            }
            role.setPermissions(permissions);
        }
        
        roleService.save(role);
        redirectAttributes.addFlashAttribute("successMessage", "Role created successfully");
        return "redirect:/admin/management/roles";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        Role role = roleService.getRoleById(id);
        if (role != null) {
            model.addAttribute("role", role);
            model.addAttribute("permissions", Arrays.asList(Permission.values()));
        }
        return "admin/role-form";
    }

    @GetMapping("/view/{id}")
    public String viewRole(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Role role = roleService.getRoleById(id);
        if (role == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Role not found!");
            return "redirect:/admin/management/roles";
        }
        model.addAttribute("role", role);
        model.addAttribute("permissions", Arrays.asList(Permission.values()));
        return "admin/role-view";
    }

    @PostMapping("/update/{id}")
    public String updateRole(@PathVariable Long id,
                             @RequestParam String name,
                             @RequestParam(required = false) Set<String> permissionNames,
                             RedirectAttributes redirectAttributes,
                             HttpServletRequest request) {
        
        Role role = roleService.getRoleById(id);
        if (role == null) {
            return "redirect:/admin/management/roles";
        }
        
        Role existingRole = roleService.findByName(name);
        if (existingRole != null && !existingRole.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Role name already exists");
            return "redirect:/admin/management/roles/edit/" + id;
        }
        
        // Store old permissions for comparison
        Set<Permission> oldPermissions = role.getPermissions() != null ? role.getPermissions() : new HashSet<>();
        
        role.setName(name);
        
        if (permissionNames != null) {
            Set<Permission> permissions = new HashSet<>();
            for (String permName : permissionNames) {
                try {
                    Permission permission = Permission.valueOf(permName);
                    permissions.add(permission);
                } catch (IllegalArgumentException e) {
                    // Invalid permission name, skip
                }
            }
            role.setPermissions(permissions);
        } else {
            role.setPermissions(new HashSet<>());
        }
        
        // Check if permissions changed
        boolean permissionsChanged = !oldPermissions.equals(role.getPermissions());
        
        roleService.save(role);
        
        // If permissions changed, invalidate sessions of all users with this role
        if (permissionsChanged) {
            List<User> usersWithRole = userService.findByRoleName(role.getName());
            for (User user : usersWithRole) {
                activeUserService.userLoggedOut(user.getUsername());
                
                // Invalidate user's session if they are the current user
                if (request.getRemoteUser() != null && request.getRemoteUser().equals(user.getUsername())) {
                    HttpSession session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }
                    // Clear the security context
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                    redirectAttributes.addFlashAttribute("warningMessage", "Role permissions changed. Please log in again.");
                    return "redirect:/admin/auth/login";
                }
            }
        }
        
        redirectAttributes.addFlashAttribute("successMessage", "Role updated successfully");
        return "redirect:/admin/management/roles";
    }

    @GetMapping("/delete/{id}")
    public String deleteRole(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        roleService.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Role deleted successfully");
        return "redirect:/admin/management/roles";
    }
}
