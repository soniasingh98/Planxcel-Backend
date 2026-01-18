package com.planxcel.planxcel.repositories;

import com.planxcel.planxcel.entities.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Task entity.
 * Provides database access methods for task queries with sprint and assignee filtering.
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Find all tasks in a specific sprint
     */
    List<Task> findBySprintId(Long sprintId);

    /**
     * Find all tasks assigned to a specific user
     */
    List<Task> findByAssigneeId(Long assigneeId);

    /**
     * Find a task by ID and sprint ID to verify task belongs to sprint
     */
    Optional<Task> findByIdAndSprintId(Long id, Long sprintId);

    /**
     * Get tasks for an employee (assigned to them or in their lead's sprints)
     */
    @Query("SELECT t FROM Task t WHERE t.sprint.lead.id = :leadId")
    List<Task> findTasksByLeadId(@Param("leadId") Long leadId);

    /**
     * Get tasks assigned to a user
     */
    @Query("SELECT t FROM Task t WHERE t.assignee.id = :userId")
    List<Task> findTasksAssignedToUser(@Param("userId") Long userId);

    /**
     * Find tasks assigned to a user in active sprints (end date >= current date)
     */
    @Query("SELECT t FROM Task t WHERE t.assignee.id = :userId AND t.sprint.endDate >= :currentDate AND t.sprint.status = 'STARTED' ORDER BY t.sprint.endDate ASC")
    List<Task> findMyTasksInActiveSprints(@Param("userId") Long userId, @Param("currentDate") LocalDateTime currentDate);
}