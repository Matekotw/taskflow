package com.taskflow.controller;

import com.taskflow.config.SecurityConfig;
import com.taskflow.dto.TaskRequest;
import com.taskflow.dto.TaskResponse;
import com.taskflow.dto.TaskStatusRequest;
import com.taskflow.entity.TaskPriority;
import com.taskflow.entity.TaskStatus;
import com.taskflow.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    private TaskResponse taskResponse(TaskStatus status) {
        return new TaskResponse(100L, "Zadanie", null, status, TaskPriority.HIGH,
                LocalDateTime.now(), null, 10L, null);
    }

    @Test
    void createTaskReturns201() throws Exception {
        when(taskService.createTask(eq(10L), any(TaskRequest.class), eq(1L)))
                .thenReturn(taskResponse(TaskStatus.TODO));

        mockMvc.perform(post("/api/projects/10/tasks")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Zadanie", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void createTaskWithUnknownPriorityReturns400() throws Exception {
        mockMvc.perform(post("/api/projects/10/tasks")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Zadanie", "priority": "SUPER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Nieprawidłowy format danych"));

        verifyNoInteractions(taskService);
    }

    @Test
    void getTaskWithTextIdReturns400() throws Exception {
        mockMvc.perform(get("/api/tasks/ID_ZADANIA")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Nieprawidłowa wartość parametru: id"));
    }

    @Test
    void changeStatusReturns200() throws Exception {
        when(taskService.changeStatus(eq(100L), any(TaskStatusRequest.class), eq(1L)))
                .thenReturn(taskResponse(TaskStatus.DONE));

        mockMvc.perform(patch("/api/tasks/100/status")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void deleteTaskReturns204() throws Exception {
        mockMvc.perform(delete("/api/tasks/100")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(100L, 1L);
    }
}
