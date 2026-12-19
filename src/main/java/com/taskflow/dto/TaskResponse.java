package com.taskflow.dto;

import com.taskflow.entity.Task;
import com.taskflow.entity.TaskPriority;
import com.taskflow.entity.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDateTime createdAt,
        LocalDate dueDate,
        Long projectId,
        Long assignedUserId
) {

    public static TaskResponse from(Task task) {
        Long assignedUserId = null;
        if (task.getAssignedUser() != null) {
            assignedUserId = task.getAssignedUser().getId();
        }

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getCreatedAt(),
                task.getDueDate(),
                task.getProject().getId(),
                assignedUserId
        );
    }
}
