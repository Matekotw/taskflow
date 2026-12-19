package com.taskflow.controller;

import com.taskflow.dto.TaskAssignRequest;
import com.taskflow.dto.TaskPriorityRequest;
import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusRequest;
import com.taskflow.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse createTask(@PathVariable Long projectId,
                                   @Valid @RequestBody TaskRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.createTask(projectId, request, userId);
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<TaskResponse> getProjectTasks(@PathVariable Long projectId,
                                              @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.getProjectTasks(projectId, userId);
    }

    @GetMapping("/tasks/{id}")
    public TaskResponse getTask(@PathVariable Long id,
                                @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.getTask(id, userId);
    }

    @PutMapping("/tasks/{id}")
    public TaskResponse updateTask(@PathVariable Long id,
                                   @Valid @RequestBody TaskRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.updateTask(id, request, userId);
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id,
                           @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        taskService.deleteTask(id, userId);
    }

    @PatchMapping("/tasks/{id}/status")
    public TaskResponse changeStatus(@PathVariable Long id,
                                     @Valid @RequestBody TaskStatusRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.changeStatus(id, request, userId);
    }

    @PatchMapping("/tasks/{id}/priority")
    public TaskResponse changePriority(@PathVariable Long id,
                                       @Valid @RequestBody TaskPriorityRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.changePriority(id, request, userId);
    }

    @PatchMapping("/tasks/{id}/assign")
    public TaskResponse assignTask(@PathVariable Long id,
                                   @RequestBody TaskAssignRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return taskService.assignTask(id, request, userId);
    }
}
