package com.example.library;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.User;
import com.example.library.repository.RoleRepository;
import com.example.library.repository.UserRepository;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@SpringBootApplication
public class LibraryTemplateApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryTemplateApplication.class, args);
    }

    @Bean
    CommandLineRunner initUsers(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder encoder
    ) {
        return args -> {
            System.out.println("=== Initializing users ===");
            
            // Ensure MASTER role exists first
            Role masterRole = roleRepository.findByName("MASTER");
            if (masterRole == null) {
                masterRole = new Role();
                masterRole.setName("MASTER");
                roleRepository.save(masterRole);
                System.out.println("Created MASTER role");
            }
            
            // Assign all permissions to MASTER role
            Set<Permission> masterPermissions = new HashSet<>(EnumSet.allOf(Permission.class));
            masterRole.setPermissions(masterPermissions);
            roleRepository.save(masterRole);
            System.out.println("MASTER role assigned all " + masterPermissions.size() + " permissions");
            
            // Ensure ADMIN role exists
            Role adminRole = roleRepository.findByName("ADMIN");
            if (adminRole == null) {
                adminRole = new Role();
                adminRole.setName("ADMIN");
                roleRepository.save(adminRole);
                System.out.println("Created ADMIN role");
            }
            
            // Assign all permissions to ADMIN role
            Set<Permission> adminPermissions = new HashSet<>(EnumSet.allOf(Permission.class));
            adminRole.setPermissions(adminPermissions);
            roleRepository.save(adminRole);
            System.out.println("ADMIN role assigned all " + adminPermissions.size() + " permissions");
            
            // Ensure MANAGER role exists
            Role managerRole = roleRepository.findByName("MANAGER");
            if (managerRole == null) {
                managerRole = new Role();
                managerRole.setName("MANAGER");
                roleRepository.save(managerRole);
                System.out.println("Created MANAGER role");
            }
            
            // Ensure USER role exists
            Role userRole = roleRepository.findByName("USER");
            if (userRole == null) {
                userRole = new Role();
                userRole.setName("USER");
                roleRepository.save(userRole);
                System.out.println("Created USER role");
            }
            
            // Assign limited permissions to USER role
            Set<Permission> userPermissions = new HashSet<>();
            userPermissions.add(Permission.VIEW_DASHBOARD);
            userPermissions.add(Permission.VIEW_BOOKS);
            userPermissions.add(Permission.VIEW_READERS);
            userRole.setPermissions(userPermissions);
            roleRepository.save(userRole);
            System.out.println("USER role assigned " + userPermissions.size() + " permissions");
            
            // Handle MASTER user - system owner
            User masterUser = userRepository.findByUsername("master");
            if (masterUser == null) {
                masterUser = new User();
                masterUser.setUsername("master");
                System.out.println("Creating new master user");
            } else {
                System.out.println("Using existing master user (id=" + masterUser.getId() + ")");
            }
            masterUser.setPassword(encoder.encode("master123"));
            masterUser.setRoles(new HashSet<>());
            masterUser.getRoles().add(masterRole);
            userRepository.save(masterUser);
            System.out.println("MASTER user saved with password=master123");
            
            // Handle admin user
            User admin = userRepository.findByUsername("admin");
            if (admin == null) {
                admin = new User();
                admin.setUsername("admin");
                System.out.println("Creating new admin user");
            } else {
                System.out.println("Using existing admin user (id=" + admin.getId() + ")");
            }
            admin.setPassword(encoder.encode("admin123"));
            admin.setRoles(new HashSet<>());
            admin.getRoles().add(adminRole);
            userRepository.save(admin);
            System.out.println("Admin user saved with password=admin123");
            
            // Handle manager user
            User manager = userRepository.findByUsername("manager");
            if (manager == null) {
                manager = new User();
                manager.setUsername("manager");
                System.out.println("Creating new manager user");
            } else {
                System.out.println("Using existing manager user (id=" + manager.getId() + ")");
            }
            manager.setPassword(encoder.encode("manager123"));
            manager.setRoles(new HashSet<>());
            manager.getRoles().add(managerRole);
            userRepository.save(manager);
            System.out.println("Manager user saved with password=manager123");
            
            // Handle regular user
            User regularUser = userRepository.findByUsername("user");
            if (regularUser == null) {
                regularUser = new User();
                regularUser.setUsername("user");
                System.out.println("Creating new regular user");
            } else {
                System.out.println("Using existing regular user (id=" + regularUser.getId() + ")");
            }
            regularUser.setPassword(encoder.encode("user123"));
            regularUser.setRoles(new HashSet<>());
            regularUser.getRoles().add(userRole);
            userRepository.save(regularUser);
            System.out.println("Regular user saved with password=user123");
            
            System.out.println("=== User initialization complete ===");
        };
    }
}
