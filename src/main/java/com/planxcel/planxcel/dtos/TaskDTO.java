package com.planxcel.planxcel.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.planxcel.planxcel.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DTO for Task requests and responses
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskDTO {

    private Long id;

    private Long sprintId;

    @NotBlank(message = "Task title is required")
    private String title;

    private String description;

    private String acceptanceCriteria;

    private TaskStatus status;

    private Long assigneeId;
    private String assigneeName;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;
}

