package com.planxcel.planxcel.controllers;

import com.planxcel.planxcel.dtos.SprintDTO;
import com.planxcel.planxcel.services.SprintService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for Sprint management endpoints
 */
@Slf4j
@RestController
@RequestMapping("/sprints")
@CrossOrigin(origins = "*", maxAge = 3600)
public class SprintController {

    @Autowired
    private SprintService sprintService;

    /**
     * Create a new sprint (LEAD only)
     * POST /api/sprints
     *
     * Request Body:
     * {
     *   "name": "Sprint 1",
     *   "description": "First sprint",
     *   "startDate": "2025-01-01T00:00:00",
     *   "endDate": "2025-01-15T23:59:59",
     *   "status": "BACKLOG"
     * }
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<SprintDTO> createSprint(@Valid @RequestBody SprintDTO sprintDTO) {
        log.info("Create sprint request received: {}", sprintDTO.getName());
        SprintDTO createdSprint = sprintService.createSprint(sprintDTO);
        return new ResponseEntity<>(createdSprint, HttpStatus.CREATED);
    }

    /**
     * Get all STARTED sprints visible to the current user
     * GET /api/sprints
     *
     * LEAD: Gets their own STARTED sprints
     * EMPLOYEE: Gets STARTED sprints from their lead
     */
    @GetMapping
    public ResponseEntity<List<SprintDTO>> getAllSprints() {
        log.info("Get all sprints request received");
        List<SprintDTO> sprints = sprintService.getAllSprints();
        return new ResponseEntity<>(sprints, HttpStatus.OK);
    }

    /**
     * Get BACKLOG sprints (LEAD only and is creator)
     * GET /api/sprints/backlog
     */
    @GetMapping("/backlog")
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<List<SprintDTO>> getBacklogSprints() {
        log.info("Get backlog sprints request received");
        List<SprintDTO> sprints = sprintService.getBacklogSprints();
        return new ResponseEntity<>(sprints, HttpStatus.OK);
    }

    /**
     * Get sprint by ID (only STARTED sprints, unless you're the lead and creator)
     * GET /api/sprints/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<SprintDTO> getSprintById(@PathVariable Long id) {
        log.info("Get sprint by ID request received: {}", id);
        SprintDTO sprint = sprintService.getSprintById(id);
        return new ResponseEntity<>(sprint, HttpStatus.OK);
    }

    /**
     * Get active sprints (end date is present or in future)
     * GET /api/sprints/active
     */
    @GetMapping("/active")
    public ResponseEntity<List<SprintDTO>> getActiveSprints() {
        log.info("Get active sprints request received");
        List<SprintDTO> sprints = sprintService.getActiveSprints();
        return new ResponseEntity<>(sprints, HttpStatus.OK);
    }

    /**
     * Update a sprint (LEAD only, must be the creator)
     * PUT /api/sprints/{id}
     *
     * Request Body:
     * {
     *   "name": "Updated Sprint 1",
     *   "description": "Updated description",
     *   "startDate": "2025-01-02T00:00:00",
     *   "endDate": "2025-01-16T23:59:59",
     *   "status": "STARTED"
     * }
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<SprintDTO> updateSprint(
            @PathVariable Long id,
            @Valid @RequestBody SprintDTO sprintDTO) {
        log.info("Update sprint request received: {}", id);
        SprintDTO updatedSprint = sprintService.updateSprint(id, sprintDTO);
        return new ResponseEntity<>(updatedSprint, HttpStatus.OK);
    }

    /**
     * Delete a sprint (LEAD only, must be the creator)
     * DELETE /api/sprints/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<Void> deleteSprint(@PathVariable Long id) {
        log.info("Delete sprint request received: {}", id);
        sprintService.deleteSprint(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}