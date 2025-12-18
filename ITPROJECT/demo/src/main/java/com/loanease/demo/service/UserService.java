package com.loanease.demo.service;

import com.loanease.demo.model.User;
import com.loanease.demo.repository.UserRepository;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class UserService implements UserDetailsService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    // ========== SPRING SECURITY ==========
    @Override
public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    User user = userRepository.findByUsername(username)
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

    String role = user.getRole(); // e.g., "ADMIN" or "USER"

    return org.springframework.security.core.userdetails.User
        .withUsername(user.getUsername())
        .password(user.getPassword())
        .roles(role)  // Use actual role from database
        .build();
}
    
    // ========== REGISTER USER ==========
    public User registerUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already exists!");
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already registered!");
        }
        
        // ENCODE PASSWORD
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        return userRepository.save(user);
    }
    
    // ========== GET USERS ==========
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
    
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    // ========== UPDATE USER ==========
    public User updateUser(User user) {
        return userRepository.save(user);
    }
    
    // ========== CHECK USER EXISTS ==========
    public boolean userExists(String username) {
        return userRepository.existsByUsername(username);
    }
    
    // ========== DELETE USER ==========
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
    
    // ========== FINANCIAL OPERATIONS ==========
    public User deposit(Long userId, Double amount) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        user.setAccountBalance(user.getAccountBalance() + amount);
        return userRepository.save(user);
    }
    
    public User withdraw(Long userId, Double amount) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getAccountBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }
        user.setAccountBalance(user.getAccountBalance() - amount);
        return userRepository.save(user);
    }

    public void saveUser(User user) {
    userRepository.save(user);
}

@Component
public class DataInitializer {

    @Autowired
    private UserService userService;

    @PostConstruct
    public void init() {
        if (userService.getUserByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@loanease.com");
            admin.setPassword("admin123"); // Ideally hashed with BCrypt
            admin.setRole("ADMIN");
            userService.registerUser(admin);
        }
    }
}

    // NOTE: REMOVED getUsersByRole() method since User model has no role field
}