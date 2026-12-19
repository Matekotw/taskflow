package com.taskflow.service;

import com.taskflow.dto.TaskAssignRequest;
import com.taskflow.dto.TaskPriorityRequest;
import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusRequest;
import com.taskflow.entity.Project;
import com.taskflow.entity.Task;
import com.taskflow.entity.User;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService projectAccessService;

    public TaskService(TaskRepository taskRepository,
                       ProjectMemberRepository projectMemberRepository,
                       UserRepository userRepository,
                       ProjectAccessService projectAccessService) {
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.projectAccessService = projectAccessService;
    }

    @Transactional
    public TaskResponse createTask(Long projectId, TaskRequest request, Long userId) {
        Project project = projectAccessService.getProjectForMember(projectId, userId);

        Task task = new Task(request.title(), request.description(), request.priority(), request.dueDate(), project);
        taskRepository.save(task);

        return TaskResponse.from(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(Long projectId, Long userId) {
        projectAccessService.getProjectForMember(projectId, userId);

        List<TaskResponse> result = new ArrayList<>();
        for (Task task : taskRepository.findByProjectIdOrderByCreatedAtAsc(projectId)) {
            result.add(TaskResponse.from(task));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(Long taskId, Long userId) {
        Task task = findTaskForMember(taskId, userId);
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request, Long userId) {
        Task task = findTaskForMember(taskId, userId);

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());

        return TaskResponse.from(task);
    }

    @Transactional
    public void deleteTask(Long taskId, Long userId) {
        Task task = findTaskForMember(taskId, userId);
        taskRepository.delete(task);
    }

    @Transactional
    public TaskResponse changeStatus(Long taskId, TaskStatusRequest request, Long userId) {
        Task task = findTaskForMember(taskId, userId);
        task.setStatus(request.status());
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse changePriority(Long taskId, TaskPriorityRequest request, Long userId) {
        Task task = findTaskForMember(taskId, userId);
        task.setPriority(request.priority());
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse assignTask(Long taskId, TaskAssignRequest request, Long userId) {
        Task task = findTaskForMember(taskId, userId);

        if (request.userId() == null) {
            task.setAssignedUser(null);
            return TaskResponse.from(task);
        }

        Long projectId = task.getProject().getId();
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, request.userId())) {
            throw new BadRequestException("Użytkownik nie jest członkiem projektu");
        }

        User assignedUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new NotFoundException("Użytkownik nie istnieje"));
        task.setAssignedUser(assignedUser);

        return TaskResponse.from(task);
    }

    private Task findTaskForMember(Long taskId, Long userId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Zadanie nie istnieje"));
        projectAccessService.checkMember(task.getProject().getId(), userId);
        return task;
    }
}
