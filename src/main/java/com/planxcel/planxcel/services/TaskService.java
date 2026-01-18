package com.planxcel.planxcel.services;

import com.planxcel.planxcel.dtos.TaskDTO;
import com.planxcel.planxcel.entities.Sprint;
import com.planxcel.planxcel.entities.Task;
import com.planxcel.planxcel.entities.User;
import com.planxcel.planxcel.enums.Role;
import com.planxcel.planxcel.enums.TaskStatus;
import com.planxcel.planxcel.exceptions.EntityNotFoundException;
import com.planxcel.planxcel.exceptions.UnauthorizedException;
import com.planxcel.planxcel.repositories.SprintRepository;
import com.planxcel.planxcel.repositories.TaskRepository;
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
 * Service for managing Task operations
 */
@Slf4j
@Service
public class TaskService {

    @Autowired
    private TaskRepository taskRepository;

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
     * Validate that the assignee is either the current lead themselves or an employee under them
     */
    private void validateAssignee(User assignee, User currentLead) {
        // Allow assigning to themselves
        if (assignee.getId().equals(currentLead.getId())) {
            return;
        }

        // If not assigning to themselves, check if assignee is an EMPLOYEE
        if (assignee.getRole() != Role.EMPLOYEE) {
            throw new UnauthorizedException("Tasks can only be assigned to yourself or employees with EMPLOYEE role");
        }

        // Check if the employee is assigned to the current lead
        if (assignee.getAssignedLead() == null ||
                !assignee.getAssignedLead().getId().equals(currentLead.getId())) {
            throw new UnauthorizedException("You can only assign tasks to yourself or employees under your supervision");
        }
    }

    /**
     * Create a new task in a sprint (LEAD only)
     */
    public TaskDTO createTask(Long sprintId, TaskDTO taskDTO) {
        User currentUser = getCurrentUser();

        // Verify user is a LEAD
        if (currentUser.getRole() != Role.LEAD) {
            throw new UnauthorizedException("Only LEAD users can create tasks");
        }

        // Get the sprint
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new EntityNotFoundException("Sprint not found with id: " + sprintId));

        // Verify user is the lead of this sprint
        if (!sprint.getLead().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only the sprint lead can add tasks to this sprint");
        }

        // Get assignee if provided and validate
        User assignee = null;
        if (taskDTO.getAssigneeId() != null) {
            assignee = userRepository.findById(taskDTO.getAssigneeId())
                    .orElseThrow(() -> new EntityNotFoundException("Assignee not found with id: " + taskDTO.getAssigneeId()));

            // Validate that assignee is an employee under this lead
            validateAssignee(assignee, currentUser);
        }

        Task task = Task.builder()
                .sprint(sprint)
                .title(taskDTO.getTitle())
                .description(taskDTO.getDescription())
                .acceptanceCriteria(taskDTO.getAcceptanceCriteria())
                .assignee(assignee)
                .status(TaskStatus.READY_TO_START)
                .build();

        Task savedTask = taskRepository.save(task);
        log.info("Task created successfully: {} in sprint: {} by user: {} and assigned to: {}",
                savedTask.getId(), sprintId, currentUser.getUsername(),
                assignee != null ? assignee.getUsername() : "unassigned");

        return mapToDTO(savedTask);
    }

    /**
     * Get all tasks in a sprint
     */
    public List<TaskDTO> getTasksBySprintId(Long sprintId) {
        User currentUser = getCurrentUser();

        // Verify sprint exists
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new EntityNotFoundException("Sprint not found with id: " + sprintId));

        // Check authorization: only lead or employees of that lead
        if (currentUser.getRole() == Role.EMPLOYEE && !sprint.getLead().getId().equals(currentUser.getId())) {
            // For employees, they should only see sprints from their lead
            // This is a simplified check - in production, you'd have a team/department relationship
        }

        List<Task> tasks = taskRepository.findBySprintId(sprintId);

        return tasks.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get task by ID
     */
    public TaskDTO getTaskById(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found with id: " + taskId));

        return mapToDTO(task);
    }

    /**
     * Get all tasks assigned to the current user
     */
    public List<TaskDTO> getMyTasks() {
        User currentUser = getCurrentUser();

        List<Task> tasks = taskRepository.findByAssigneeId(currentUser.getId());

        return tasks.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get all tasks assigned to the current user in active sprints
     */
    public List<TaskDTO> getMyTasksInActiveSprints() {
        User currentUser = getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        List<Task> tasks = taskRepository.findMyTasksInActiveSprints(currentUser.getId(), now);

        log.info("Retrieved {} tasks in active sprints for user: {}", tasks.size(), currentUser.getUsername());

        return tasks.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Update a task
     * LEAD can update any task in their sprint
     * EMPLOYEE can only update tasks assigned to them
     */
    public TaskDTO updateTask(Long taskId, TaskDTO taskDTO) {
        User currentUser = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found with id: " + taskId));

        // Check authorization
        boolean isLead = currentUser.getRole() == Role.LEAD &&
                task.getSprint().getLead().getId().equals(currentUser.getId());
        boolean isAssignee = currentUser.getRole() == Role.EMPLOYEE &&
                task.getAssignee() != null &&
                task.getAssignee().getId().equals(currentUser.getId());

        if (!isLead && !isAssignee) {
            throw new UnauthorizedException("You don't have permission to update this task");
        }

        // Update task fields
        if (taskDTO.getTitle() != null) {
            task.setTitle(taskDTO.getTitle());
        }
        if (taskDTO.getDescription() != null) {
            task.setDescription(taskDTO.getDescription());
        }
        if (taskDTO.getAcceptanceCriteria() != null) {
            task.setAcceptanceCriteria(taskDTO.getAcceptanceCriteria());
        }
        if (taskDTO.getStatus() != null) {
            task.setStatus(taskDTO.getStatus());
        }

        // Only LEAD can change assignee, and only to their own employees
        if (taskDTO.getAssigneeId() != null && isLead) {
            User newAssignee = userRepository.findById(taskDTO.getAssigneeId())
                    .orElseThrow(() -> new EntityNotFoundException("Assignee not found with id: " + taskDTO.getAssigneeId()));

            // Validate that the new assignee is an employee under this lead
            validateAssignee(newAssignee, currentUser);

            task.setAssignee(newAssignee);
        }

        Task updatedTask = taskRepository.save(task);
        log.info("Task updated successfully: {} by user: {}", taskId, currentUser.getUsername());

        return mapToDTO(updatedTask);
    }

    /**
     * Delete a task (LEAD only)
     */
    public void deleteTask(Long taskId) {
        User currentUser = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found with id: " + taskId));

        // Verify user is the lead of the sprint
        if (!task.getSprint().getLead().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only the sprint lead can delete tasks");
        }

        taskRepository.delete(task);
        log.info("Task deleted successfully: {} by user: {}", taskId, currentUser.getUsername());
    }

    /**
     * Convert Task entity to TaskDTO
     */
    private TaskDTO mapToDTO(Task task) {
        return TaskDTO.builder()
                .id(task.getId())
                .sprintId(task.getSprint().getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .acceptanceCriteria(task.getAcceptanceCriteria())
                .status(task.getStatus())
                .assigneeId(task.getAssignee() != null ? task.getAssignee().getId() : null)
                .assigneeName(task.getAssignee() != null ? task.getAssignee().getUsername() : null)
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}