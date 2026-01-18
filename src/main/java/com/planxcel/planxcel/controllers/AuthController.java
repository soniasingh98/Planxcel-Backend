package com.planxcel.planxcel.controllers;

import com.planxcel.planxcel.dtos.AuthResponse;
import com.planxcel.planxcel.dtos.LoginRequest;
import com.planxcel.planxcel.dtos.RegisterRequest;
import com.planxcel.planxcel.dtos.TeamResponse;
import com.planxcel.planxcel.services.AuthService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for authentication endpoints (Login and Register)
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * Register a new user
     * POST /api/auth/register
     *
     * Request Body:
     * {
     *   "username": "john_doe",
     *   "email": "john@example.com",
     *   "password": "password123",
     *   "role": "LEAD" or "EMPLOYEE"
     *   "leadId": optional (required if role is EMPLOYEE)
     * }
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        log.info("Register request received for username: {}", registerRequest.getUsername());
        AuthResponse response = authService.register(registerRequest);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Login user
     * POST /api/auth/login
     *
     * Request Body:
     * {
     *   "username": "john_doe",
     *   "password": "password123"
     * }
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("Login request received for username: {}", loginRequest.getUsername());
        AuthResponse response = authService.authenticate(loginRequest);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all LEAD users
     * GET /api/auth/leads
     */
    @GetMapping("/leads")
    public ResponseEntity<List<AuthResponse>> getAllLeads() {
        log.info("Get all leads request received");
        List<AuthResponse> leads = authService.getAllLeads();
        return new ResponseEntity<>(leads, HttpStatus.OK);
    }

    /**
     * Get team members (lead + employees)
     * GET /api/auth/my-employees
     *
     * Accessible to users with LEAD or EMPLOYEE role
     * - If LEAD: returns their team (themselves + their employees)
     * - If EMPLOYEE: returns their team (their lead + sibling employees)
     *
     * Response:
     * {
     *   "lead": { "userId": 1, "username": "john_lead", "email": "john@example.com", "role": "LEAD" },
     *   "employees": [
     *     { "userId": 2, "username": "employee1", "email": "emp1@example.com", "role": "EMPLOYEE" },
     *     { "userId": 3, "username": "employee2", "email": "emp2@example.com", "role": "EMPLOYEE" }
     *   ],
     *   "totalMembers": 3
     * }
     */
    @GetMapping("/my-team")
    @PreAuthorize("hasAnyAuthority('ROLE_LEAD', 'ROLE_EMPLOYEE')")
    public ResponseEntity<TeamResponse> getMyTeam() {
        log.info("Get my team request received");
        TeamResponse team = authService.getMyTeam();
        return new ResponseEntity<>(team, HttpStatus.OK);
    }
}

