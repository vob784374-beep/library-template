package com.example.library.service;

import com.example.library.entity.Role;

import java.util.List;

public interface RoleService {
    List<Role> findAll();
    List<Role> getAllRoles();
    Role getRoleById(Long id);
    Role findById(Long id);
    Role save(Role role);
    Role saveRole(Role role);
    void deleteById(Long id);
    void deleteRole(Long id);
    Role findByName(String name);
}
