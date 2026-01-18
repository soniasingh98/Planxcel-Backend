package com.planxcel.planxcel.controllers;

import com.planxcel.planxcel.dtos.TaskDTO;
import com.planxcel.planxcel.services.TaskService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for Task management endpoints
 */
@Slf4j
@RestController
@RequestMapping("/tasks")
@CrossOrigin(origins = "*", maxAge = 3600)
public class TaskController {

    @Autowired
    private TaskService taskService;

    /**
     * Create a new task in a sprint (LEAD only)
     * POST /api/tasks
     *
     * Request Body:
     * {
     *   "sprintId": 1,
     *   "title": "Task 1",
     *   "description": "Task description",
     *   "acceptanceCriteria": "Must work correctly",
     *   "assigneeId": 2
     * }
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<TaskDTO> createTask(@Valid @RequestBody TaskDTO taskDTO) {
        log.info("Create task request received: {}", taskDTO.getTitle());
        TaskDTO createdTask = taskService.createTask(taskDTO.getSprintId(), taskDTO);
        return new ResponseEntity<>(createdTask, HttpStatus.CREATED);
    }

    /**
     * Get all tasks in a sprint
     * GET /api/tasks/sprint/{sprintId}
     *
     * Accessible to: LEAD (who created sprint) and EMPLOYEE (of that lead)
     */
    @GetMapping("/sprint/{sprintId}")
    public ResponseEntity<List<TaskDTO>> getTasksBySprintId(@PathVariable Long sprintId) {
        log.info("Get tasks by sprint ID request received: {}", sprintId);
        List<TaskDTO> tasks = taskService.getTasksBySprintId(sprintId);
        return new ResponseEntity<>(tasks, HttpStatus.OK);
    }

    /**
     * Get task by ID
     * GET /api/tasks/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO> getTaskById(@PathVariable Long id) {
        log.info("Get task by ID request received: {}", id);
        TaskDTO task = taskService.getTaskById(id);
        return new ResponseEntity<>(task, HttpStatus.OK);
    }

    /**
     * Get all tasks assigned to the current user
     * GET /api/tasks/assigned/me
     */
    @GetMapping("/assigned/me")
    public ResponseEntity<List<TaskDTO>> getMyTasks() {
        log.info("Get my tasks request received");
        List<TaskDTO> tasks = taskService.getMyTasks();
        return new ResponseEntity<>(tasks, HttpStatus.OK);
    }

    /**
     * Get all tasks assigned to the current user in active sprints
     * GET /api/tasks/assigned/me/active
     */
    @GetMapping("/assigned/me/active")
    public ResponseEntity<List<TaskDTO>> getMyTasksInActiveSprints() {
        log.info("Get my tasks in active sprints request received");
        List<TaskDTO> tasks = taskService.getMyTasksInActiveSprints();
        return new ResponseEntity<>(tasks, HttpStatus.OK);
    }

    /**
     * Update a task
     * PUT /api/tasks/{id}
     *
     * LEAD can update any task
     * EMPLOYEE can only update if assigned to them
     *
     * Request Body:
     * {
     *   "title": "Updated task title",
     *   "description": "Updated description",
     *   "status": "IN_DEV",
     *   "acceptanceCriteria": "Updated criteria",
     *   "assigneeId": 3
     * }
     */
    @PutMapping("/{id}")
    public ResponseEntity<TaskDTO> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskDTO taskDTO) {
        log.info("Update task request received: {}", id);
        TaskDTO updatedTask = taskService.updateTask(id, taskDTO);
        return new ResponseEntity<>(updatedTask, HttpStatus.OK);
    }

    /**
     * Delete a task (LEAD only)
     * DELETE /api/tasks/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_LEAD')")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        log.info("Delete task request received: {}", id);
        taskService.deleteTask(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}

