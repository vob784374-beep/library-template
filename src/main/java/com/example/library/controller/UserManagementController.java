package com.example.library.controller;

import com.example.library.entity.FileResource;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.service.ActiveUserService;
import com.example.library.service.FileResourceService;
import com.example.library.service.RoleService;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Controller
@RequestMapping("/admin/management/users")
public class UserManagementController {

    private final UserService userService;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final FileResourceService fileResourceService;
    private final ActiveUserService activeUserService;

    @Autowired
    public UserManagementController(UserService userService, RoleService roleService, 
                                    PasswordEncoder passwordEncoder, FileResourceService fileResourceService,
                                    ActiveUserService activeUserService) {
        this.userService = userService;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
        this.fileResourceService = fileResourceService;
        this.activeUserService = activeUserService;
    }

    @GetMapping
    public String listUsers(@RequestParam(required = false) String search, Model model) {
        List<User> users;
        List<Role> roles = roleService.getAllRoles();
        
        if (search != null && !search.trim().isEmpty()) {
            users = userService.searchUsers(search);
            model.addAttribute("search", search);
        } else {
            users = userService.getAllUsers();
        }
        
        model.addAttribute("users", users);
        model.addAttribute("roles", roles);
        model.addAttribute("totalCount", users.size());
        return "admin/users";
    }

    @GetMapping("/active")
    public String listActiveUsers(Model model) {
        List<ActiveUserService.LastActiveInfo> usersActivity = activeUserService.getAllUsersActivity();
        
        // Get all users from database
        List<User> allUsers = userService.getAllUsers();
        
        // Ensure all users are in the activity list (even if not logged in yet)
        for (User user : allUsers) {
            boolean found = false;
            for (ActiveUserService.LastActiveInfo info : usersActivity) {
                if (info.getUser().getId().equals(user.getId())) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                usersActivity.add(new ActiveUserService.LastActiveInfo(user, null, false));
            }
        }
        
        // Sort: online users first, then by last active time
        usersActivity.sort((a, b) -> {
            if (a.isOnline() && !b.isOnline()) return -1;
            if (!a.isOnline() && b.isOnline()) return 1;
            if (a.getLastActive() == null && b.getLastActive() == null) return 0;
            if (a.getLastActive() == null) return 1;
            if (b.getLastActive() == null) return -1;
            return b.getLastActive().compareTo(a.getLastActive());
        });
        
        model.addAttribute("usersActivity", usersActivity);
        model.addAttribute("onlineCount", activeUserService.getOnlineUserCount());
        model.addAttribute("totalUsers", allUsers.size());
        return "admin/active-users";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("roles", roleService.getAllRoles());
        // Only get images from "avatar" category
        model.addAttribute("availableImages", fileResourceService.getFilesByTypeAndCategory(FileResource.FileType.IMAGE, "avatar"));
        return "admin/user-form";
    }

    @PostMapping("/save")
    public String saveUser(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam(required = false) String firstName,
                           @RequestParam(required = false) String lastName,
                           @RequestParam(required = false) Set<Long> roleIds,
                           @RequestParam(required = false) Long avatarId,
                           RedirectAttributes redirectAttributes) {
        
        if (userService.findByUsername(username) != null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username already exists");
            return "redirect:/admin/management/users/new";
        }
        
        User user = new User(username, passwordEncoder.encode(password));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        
        if (roleIds != null && !roleIds.isEmpty()) {
            Set<Role> roles = new HashSet<>();
            for (Long roleId : roleIds) {
                Role role = roleService.getRoleById(roleId);
                if (role != null) {
                    roles.add(role);
                }
            }
            user.setRoles(roles);
        }
        
        // Set avatar from Cloudinary
        if (avatarId != null) {
            fileResourceService.getFileById(avatarId).ifPresent(user::setAvatar);
        }
        
        userService.saveUser(user);
        redirectAttributes.addFlashAttribute("successMessage", "User created successfully");
        return "redirect:/admin/management/users";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        User user = userService.findById(id);
        if (user != null) {
            model.addAttribute("user", user);
            model.addAttribute("roles", roleService.getAllRoles());
            // Only get images from "avatar" category
            model.addAttribute("availableImages", fileResourceService.getFilesByTypeAndCategory(FileResource.FileType.IMAGE, "avatar"));
        }
        return "admin/user-form";
    }

    @GetMapping("/view/{id}")
    public String viewUser(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        User user = userService.findById(id);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found!");
            return "redirect:/admin/management/users";
        }
        model.addAttribute("user", user);
        model.addAttribute("roles", roleService.getAllRoles());
        return "admin/user-view";
    }

    @PostMapping("/update/{id}")
    public String updateUser(@PathVariable Long id,
                             @RequestParam String username,
                             @RequestParam(required = false) String password,
                             @RequestParam(required = false) String firstName,
                             @RequestParam(required = false) String lastName,
                             @RequestParam(required = false) Set<Long> roleIds,
                             @RequestParam(required = false) Long avatarId,
                             RedirectAttributes redirectAttributes,
                             HttpServletRequest request) {
        
        User user = userService.findById(id);
        if (user == null) {
            return "redirect:/admin/management/users";
        }
        
        User existingUser = userService.findByUsername(username);
        if (existingUser != null && !existingUser.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username already exists");
            return "redirect:/admin/management/users/edit/" + id;
        }
        
        // Check if roles are being changed
        boolean rolesChanged = false;
        
        // Get old role IDs for comparison
        Set<Long> oldRoleIds = new HashSet<>();
        if (user.getRoles() != null) {
            for (Role r : user.getRoles()) {
                oldRoleIds.add(r.getId());
            }
        }
        
        // Get new role IDs
        Set<Long> newRoleIds = new HashSet<>();
        if (roleIds != null) {
            newRoleIds.addAll(roleIds);
        }
        
        // Compare role IDs (not objects)
        if (!oldRoleIds.equals(newRoleIds)) {
            rolesChanged = true;
        }
        
        // Build new roles set
        Set<Role> newRoles = new HashSet<>();
        if (roleIds != null && !roleIds.isEmpty()) {
            for (Long roleId : roleIds) {
                Role role = roleService.getRoleById(roleId);
                if (role != null) {
                    newRoles.add(role);
                }
            }
        }
        
        // Clear old roles first (important for @ManyToMany)
        user.getRoles().clear();
        user.getRoles().addAll(newRoles);
        
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        
        if (password != null && !password.isEmpty()) {
            user.setPassword(passwordEncoder.encode(password));
        }
        
        // Update avatar from Cloudinary
        if (avatarId != null) {
            fileResourceService.getFileById(avatarId).ifPresent(user::setAvatar);
        } else {
            user.setAvatar(null);
        }
        
        userService.saveUser(user);
        
        // If roles changed, invalidate the user's session to force re-login
        if (rolesChanged) {
            activeUserService.userLoggedOut(user.getUsername());
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            // Also clear the security context
            SecurityContextHolder.clearContext();
            redirectAttributes.addFlashAttribute("warningMessage", "User roles changed. Please log in again.");
            return "redirect:/admin/auth/login";
        }
        
        redirectAttributes.addFlashAttribute("successMessage", "User updated successfully");
        return "redirect:/admin/management/users";
    }

    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.deleteUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully");
        return "redirect:/admin/management/users";
    }
}
