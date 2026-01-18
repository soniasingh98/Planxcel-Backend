package com.planxcel.planxcel.services;

import com.planxcel.planxcel.dtos.AuthResponse;
import com.planxcel.planxcel.dtos.LoginRequest;
import com.planxcel.planxcel.dtos.RegisterRequest;
import com.planxcel.planxcel.dtos.TeamResponse;
import com.planxcel.planxcel.entities.User;
import com.planxcel.planxcel.enums.Role;
import com.planxcel.planxcel.exceptions.EntityNotFoundException;
import com.planxcel.planxcel.repositories.UserRepository;
import com.planxcel.planxcel.security.jwt.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for handling authentication operations (login and register)
 */
@Slf4j
@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    /**
     * Register a new user
     */
    public AuthResponse register(RegisterRequest registerRequest) {
        // Check if username already exists
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        // Check if email already exists
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        // Validate role
        Role role;
        try {
            role = Role.valueOf(registerRequest.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid role. Must be LEAD or EMPLOYEE");
        }

        // If registering as EMPLOYEE, validate and assign lead
        User assignedLead = null;
        if (role == Role.EMPLOYEE) {
            if (registerRequest.getLeadId() == null) {
                throw new RuntimeException("Lead ID is required for EMPLOYEE role");
            }

            assignedLead = userRepository.findById(registerRequest.getLeadId())
                    .orElseThrow(() -> new RuntimeException("Lead not found with id: " + registerRequest.getLeadId()));

            // Verify that the assigned user is actually a LEAD
            if (assignedLead.getRole() != Role.LEAD) {
                throw new RuntimeException("Assigned user is not a LEAD");
            }
        } else if (role == Role.LEAD && registerRequest.getLeadId() != null) {
            throw new RuntimeException("LEAD users cannot be assigned to another lead");
        }

        User user = User.builder()
                .username(registerRequest.getUsername())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(role)
                .assignedLead(assignedLead)  // ADD THIS LINE
                .build();

        User savedUser = userRepository.save(user);

        log.info("User registered successfully: {}", savedUser.getUsername());

        // Generate token
        String token = jwtTokenProvider.generateTokenFromUsername(savedUser.getUsername());

        return AuthResponse.builder()
                .userId(savedUser.getId())
                .username(savedUser.getUsername())
                .email(savedUser.getEmail())
                .role(savedUser.getRole().name())
                .token(token)
                .message("User registered successfully")
                .build();
    }

    /**
     * Authenticate user and generate JWT token
     */
    public AuthResponse authenticate(LoginRequest loginRequest) {
        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(),
                            loginRequest.getPassword()
                    )
            );

            // Get user details
            User user = userRepository.findByUsername(loginRequest.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Generate JWT token
            String token = jwtTokenProvider.generateToken(authentication);

            log.info("User logged in successfully: {}", user.getUsername());

            return AuthResponse.builder()
                    .userId(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .role(user.getRole().name())
                    .token(token)
                    .message("Login successful")
                    .build();

        } catch (Exception e) {
            log.error("Authentication failed: {}", e.getMessage());
            throw new RuntimeException("Invalid username or password");
        }
    }

    /**
     * Get all LEAD users in the system
     */
    public List<AuthResponse> getAllLeads() {
        List<User> leads = userRepository.findByRole(Role.LEAD);

        log.info("Retrieved {} leads from the system", leads.size());

        return leads.stream()
                .map(lead -> AuthResponse.builder()
                        .userId(lead.getId())
                        .username(lead.getUsername())
                        .email(lead.getEmail())
                        .role(lead.getRole().name())
                        .build())
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assert authentication != null;
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + username));
    }

    /**
     * Get team members (lead + employees)
     * Accessible by both LEAD and their assigned EMPLOYEEs
     */
    public TeamResponse getMyTeam() {
        User currentUser = getCurrentUser();
        User lead;

        // Determine the lead based on current user's role
        if (currentUser.getRole() == Role.LEAD) {
            lead = currentUser;
        } else if (currentUser.getRole() == Role.EMPLOYEE) {
            // For employees, get their assigned lead
            if (currentUser.getAssignedLead() == null) {
                throw new RuntimeException("Employee is not assigned to any lead");
            }
            lead = currentUser.getAssignedLead();
        } else {
            throw new RuntimeException("Invalid user role");
        }

        // Get all employees assigned to this lead
        List<User> employees = userRepository.findByAssignedLeadId(lead.getId());

        log.info("Retrieved team for lead: {} with {} employees", lead.getUsername(), employees.size());

        // Convert lead to AuthResponse
        AuthResponse leadResponse = AuthResponse.builder()
                .userId(lead.getId())
                .username(lead.getUsername())
                .email(lead.getEmail())
                .role(lead.getRole().name())
                .build();

        // Convert employees to AuthResponse list
        List<AuthResponse> employeeResponses = employees.stream()
                .map(employee -> AuthResponse.builder()
                        .userId(employee.getId())
                        .username(employee.getUsername())
                        .email(employee.getEmail())
                        .role(employee.getRole().name())
                        .build())
                .collect(java.util.stream.Collectors.toList());

        return TeamResponse.builder()
                .lead(leadResponse)
                .employees(employeeResponses)
                .totalMembers(employeeResponses.size() + 1) // +1 for the lead
                .build();
    }
}

