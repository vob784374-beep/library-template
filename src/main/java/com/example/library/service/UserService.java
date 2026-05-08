package com.example.library.service;

import java.util.List;
import java.util.Optional;

import com.example.library.entity.User;

public interface UserService {
    List<User> findAll();
    List<User> getAllUsers();
    Optional<User> getUserById(Long id);
    User findByUsername(String username);
    User findByUsernameWithAvatar(String username);
    User findById(Long id);
    User save(User user);
    User saveUser(User user);
    void deleteById(Long id);
    void deleteUser(Long id);
    List<User> searchUsers(String search);
    List<User> findByRoleName(String roleName);
}
