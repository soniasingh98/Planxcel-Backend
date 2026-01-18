package com.planxcel.planxcel.services;

import com.planxcel.planxcel.dtos.SprintDTO;
import com.planxcel.planxcel.entities.Sprint;
import com.planxcel.planxcel.entities.User;
import com.planxcel.planxcel.enums.Role;
import com.planxcel.planxcel.enums.SprintStatus;
import com.planxcel.planxcel.exceptions.EntityNotFoundException;
import com.planxcel.planxcel.exceptions.UnauthorizedException;
import com.planxcel.planxcel.repositories.SprintRepository;
import com.planxcel.planxcel.repositories.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing Sprint operations
 */
@Slf4j
@Service
public class SprintService {

    @Autowired
    private SprintRepository sprintRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + username));
    }

    /**
     * Create a new sprint (LEAD only)
     */
    public SprintDTO createSprint(SprintDTO sprintDTO) {
        User currentUser = getCurrentUser();

        // Verify user is a LEAD
        if (currentUser.getRole() != Role.LEAD) {
            throw new UnauthorizedException("Only LEAD users can create sprints");
        }

        // Validate dates
        if (sprintDTO.getStartDate().isAfter(sprintDTO.getEndDate())) {
            throw new IllegalArgumentException("Start date must be before end date");
        }

        Sprint sprint = Sprint.builder()
                .name(sprintDTO.getName())
                .description(sprintDTO.getDescription())
                .lead(currentUser)
                .startDate(sprintDTO.getStartDate())
                .endDate(sprintDTO.getEndDate())
                .status(sprintDTO.getStatus() != null ? sprintDTO.getStatus() : SprintStatus.BACKLOG)
                .build();

        Sprint savedSprint = sprintRepository.save(sprint);
        log.info("Sprint created successfully: {} by user: {}", savedSprint.getId(), currentUser.getUsername());

        return mapToDTO(savedSprint);
    }

    /**
     * Get all STARTED sprints visible to the current user
     * - LEAD: see only their own STARTED sprints
     * - EMPLOYEE: see STARTED sprints from their lead
     */
    public List<SprintDTO> getAllSprints() {
        User currentUser = getCurrentUser();

        List<Sprint> sprints;
        if (currentUser.getRole() == Role.LEAD) {
            // LEAD sees only their own STARTED sprints (latest first)
            sprints = sprintRepository.findByLeadIdAndStatusOrderByCreatedAtDesc(currentUser.getId(), SprintStatus.STARTED);
        } else {
            // EMPLOYEE sees STARTED sprints from their assigned lead (latest first)
            if (currentUser.getAssignedLead() == null) {
                throw new UnauthorizedException("You are not assigned to any lead. Please contact your administrator.");
            }

            sprints = sprintRepository.findByLeadIdAndStatusOrderByCreatedAtDesc(currentUser.getAssignedLead().getId(), SprintStatus.STARTED);
        }

        return sprints.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get BACKLOG sprints (LEAD only - only their own backlog sprints)
     */
    public List<SprintDTO> getBacklogSprints() {
        User currentUser = getCurrentUser();

        // Verify user is a LEAD
        if (currentUser.getRole() != Role.LEAD) {
            throw new UnauthorizedException("Only LEAD users can view backlog sprints");
        }

        // LEAD sees only their own BACKLOG sprints (where they are the creator)
        List<Sprint> sprints = sprintRepository.findByLeadIdAndStatusOrderByCreatedAtDesc(currentUser.getId(), SprintStatus.BACKLOG);

        return sprints.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get sprint by ID
     * - BACKLOG sprints: Only accessible by the creator (LEAD)
     * - Other status sprints: Accessible by everyone
     **/
    public SprintDTO getSprintById(Long sprintId) {
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new EntityNotFoundException("Sprint not found with id: " + sprintId));

        User currentUser = getCurrentUser();

        // If sprint is BACKLOG, only the creator can access it
        if (sprint.getStatus() == SprintStatus.BACKLOG) {
            if (currentUser.getRole() != Role.LEAD || !sprint.getLead().getId().equals(currentUser.getId())) {
                throw new UnauthorizedException("Only the sprint creator can view backlog sprints");
            }
        }
        // For all other statuses, everyone can access

        return mapToDTO(sprint);
    }

    /**
     * Get active sprints (status is STARTED and end date is present or in future)
     * - LEAD: see only their own active sprints
     * - EMPLOYEE: see active sprints from their assigned lead
     */
    public List<SprintDTO> getActiveSprints() {
        User currentUser = getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        List<Sprint> sprints;
        if (currentUser.getRole() == Role.LEAD) {
            // LEAD sees only their own STARTED sprints
            sprints = sprintRepository.findByLeadIdAndStatusOrderByCreatedAtDesc(currentUser.getId(), SprintStatus.STARTED);
            log.info("Retrieved {} STARTED sprints for LEAD: {}", sprints.size(), currentUser.getUsername());
        } else {
            // EMPLOYEE sees STARTED sprints from their assigned lead
            if (currentUser.getAssignedLead() == null) {
                throw new UnauthorizedException("You are not assigned to any lead. Please contact your administrator.");
            }
            sprints = sprintRepository.findByLeadIdAndStatus(currentUser.getAssignedLead().getId(), SprintStatus.STARTED);
            log.info("Retrieved {} STARTED sprints for EMPLOYEE: {} from lead: {}",
                    sprints.size(), currentUser.getUsername(), currentUser.getAssignedLead().getUsername());
        }

        // Filter by end date - keep only sprints whose end date is in present or future
        List<Sprint> activeSprints = sprints.stream()
                .filter(sprint -> !sprint.getEndDate().isBefore(now))
                .toList();

        log.info("Filtered to {} active sprints (end date >= now)", activeSprints.size());

        return activeSprints.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Update a sprint (LEAD only, must be the creator)
     */
    public SprintDTO updateSprint(Long sprintId, SprintDTO sprintDTO) {
        User currentUser = getCurrentUser();

        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new EntityNotFoundException("Sprint not found with id: " + sprintId));

        // Verify user is the lead of this sprint (must be the creator)
        if (!sprint.getLead().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only the sprint creator can update this sprint");
        }

        // Validate dates if provided
        if (sprintDTO.getStartDate() != null && sprintDTO.getEndDate() != null) {
            if (sprintDTO.getStartDate().isAfter(sprintDTO.getEndDate())) {
                throw new IllegalArgumentException("Start date must be before end date");
            }
            sprint.setStartDate(sprintDTO.getStartDate());
            sprint.setEndDate(sprintDTO.getEndDate());
        }

        // Update other fields
        if (sprintDTO.getName() != null) {
            sprint.setName(sprintDTO.getName());
        }
        if (sprintDTO.getDescription() != null) {
            sprint.setDescription(sprintDTO.getDescription());
        }
        if (sprintDTO.getStatus() != null) {
            sprint.setStatus(sprintDTO.getStatus());
        }

        Sprint updatedSprint = sprintRepository.save(sprint);
        log.info("Sprint updated successfully: {} by user: {}", sprintId, currentUser.getUsername());

        return mapToDTO(updatedSprint);
    }

    /**
     * Delete a sprint (LEAD only, must be the creator)
     */
    public void deleteSprint(Long sprintId) {
        User currentUser = getCurrentUser();

        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new EntityNotFoundException("Sprint not found with id: " + sprintId));

        // Verify user is the lead of this sprint (must be the creator)
        if (!sprint.getLead().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only the sprint creator can delete this sprint");
        }

        sprintRepository.delete(sprint);
        log.info("Sprint deleted successfully: {} by user: {}", sprintId, currentUser.getUsername());
    }

    /**
     * Convert Sprint entity to SprintDTO
     */
    private SprintDTO mapToDTO(Sprint sprint) {
        return SprintDTO.builder()
                .id(sprint.getId())
                .name(sprint.getName())
                .description(sprint.getDescription())
                .startDate(sprint.getStartDate())
                .endDate(sprint.getEndDate())
                .status(sprint.getStatus())
                .leadId(sprint.getLead().getId())
                .leadName(sprint.getLead().getUsername())
                .createdAt(sprint.getCreatedAt())
                .updatedAt(sprint.getUpdatedAt())
                .build();
    }
}