package com.taskflow.dto;

import com.taskflow.entity.TaskPriority;
import jakarta.validation.constraints.NotNull;

public record TaskPriorityRequest(@NotNull TaskPriority priority) {
}
