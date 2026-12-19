package com.taskflow.service;

import com.taskflow.dto.TaskAssignRequest;
import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusRequest;
import com.taskflow.entity.Project;
import com.taskflow.entity.Task;
import com.taskflow.entity.TaskPriority;
import com.taskflow.entity.TaskStatus;
import com.taskflow.entity.User;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectAccessService projectAccessService;

    @InjectMocks
    private TaskService taskService;

    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        User owner = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(owner, "id", 1L);
        project = new Project("Projekt", null, owner);
        ReflectionTestUtils.setField(project, "id", 10L);
        task = new Task("Zadanie", "Opis", TaskPriority.HIGH, null, project);
        ReflectionTestUtils.setField(task, "id", 100L);
    }

    @Test
    void createTaskSavesTaskWithStatusTodo() {
        when(projectAccessService.getProjectForMember(10L, 1L)).thenReturn(project);
        TaskRequest request = new TaskRequest("Nowe zadanie", null, TaskPriority.MEDIUM, LocalDate.of(2027, 1, 31));

        TaskResponse response = taskService.createTask(10L, request, 1L);

        verify(taskRepository).save(any(Task.class));
        assertEquals(TaskStatus.TODO, response.status());
        assertEquals("Nowe zadanie", response.title());
        assertEquals(10L, response.projectId());
    }

    @Test
    void createTaskThrowsWhenUserIsNotMember() {
        when(projectAccessService.getProjectForMember(10L, 2L))
                .thenThrow(new ForbiddenException("Brak dostępu do projektu"));
        TaskRequest request = new TaskRequest("Zadanie", null, TaskPriority.LOW, null);

        assertThrows(ForbiddenException.class, () -> taskService.createTask(10L, request, 2L));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskChangesFieldsButNotStatus() {
        task.setStatus(TaskStatus.IN_PROGRESS);
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        TaskRequest request = new TaskRequest("Nowy tytuł", "Nowy opis", TaskPriority.LOW, LocalDate.of(2027, 2, 1));

        taskService.updateTask(100L, request, 1L);

        assertEquals("Nowy tytuł", task.getTitle());
        assertEquals(TaskPriority.LOW, task.getPriority());
        assertEquals(LocalDate.of(2027, 2, 1), task.getDueDate());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
    }

    @Test
    void deleteTaskDeletesTask() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));

        taskService.deleteTask(100L, 1L);

        verify(projectAccessService).checkMember(10L, 1L);
        verify(taskRepository).delete(task);
    }

    @Test
    void deleteTaskThrowsWhenTaskDoesNotExist() {
        when(taskRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> taskService.deleteTask(100L, 1L));
        verify(taskRepository, never()).delete(any());
    }

    @Test
    void changeStatusUpdatesStatus() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.changeStatus(100L, new TaskStatusRequest(TaskStatus.DONE), 1L);

        assertEquals(TaskStatus.DONE, response.status());
    }

    @Test
    void assignTaskThrowsWhenUserIsNotProjectMember() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> taskService.assignTask(100L, new TaskAssignRequest(2L), 1L));
    }

    @Test
    void assignTaskSetsAssignedUser() {
        User jan = new User("jan", "jan@example.com", "hash");
        ReflectionTestUtils.setField(jan, "id", 2L);
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(jan));

        TaskResponse response = taskService.assignTask(100L, new TaskAssignRequest(2L), 1L);

        assertEquals(2L, response.assignedUserId());
    }
}
