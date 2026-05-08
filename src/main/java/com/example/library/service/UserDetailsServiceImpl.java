package com.example.library.service;

import com.example.library.entity.User;
import com.example.library.entity.Role;
import com.example.library.entity.Permission;
import com.example.library.repository.UserRepository;
import com.example.library.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        System.out.println("DEBUG: Loading user with username: " + username);
        User user = userRepository.findByUsername(username);
        if (user == null) {
            System.out.println("DEBUG: User not found in database: " + username);
            throw new UsernameNotFoundException("User not found: " + username);
        }
        
        System.out.println("DEBUG: User found in database: " + user.getUsername());
        
        // Load authorities from roles and permissions
        Set<GrantedAuthority> authorities = new HashSet<>();
        
        for (Role role : user.getRoles()) {
            // Add role as authority
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
            
            // Add permissions from role
            for (Permission perm : role.getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(perm.name()));
            }
        }
        
        UserDetails userDetails = new org.springframework.security.core.userdetails.User(
            user.getUsername(),
            user.getPassword(),
            authorities
        );
        System.out.println("DEBUG: Created UserDetails with username: " + userDetails.getUsername());
        System.out.println("DEBUG: Authorities: " + authorities);
        return userDetails;
    }
}
