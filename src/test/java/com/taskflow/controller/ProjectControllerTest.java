package com.taskflow.controller;

import com.taskflow.config.SecurityConfig;
import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @Test
    void createProjectWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Projekt"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectReturns201() throws Exception {
        when(projectService.createProject(any(ProjectRequest.class), eq(1L)))
                .thenReturn(new ProjectResponse(10L, "Projekt", null, LocalDateTime.now(), 1L));

        mockMvc.perform(post("/api/projects")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Projekt"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Projekt"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createProjectWithBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        verifyNoInteractions(projectService);
    }

    @Test
    void getMyProjectsReturnsList() throws Exception {
        when(projectService.getMyProjects(1L))
                .thenReturn(List.of(new ProjectResponse(10L, "Projekt", null, LocalDateTime.now(), 1L)));

        mockMvc.perform(get("/api/projects")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Projekt"));
    }

    @Test
    void getProjectWithoutAccessReturns403() throws Exception {
        when(projectService.getProject(10L, 2L)).thenThrow(new ForbiddenException("Brak dostępu do projektu"));

        mockMvc.perform(get("/api/projects/10")
                        .with(jwt().jwt(token -> token.subject("2"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Brak dostępu do projektu"));
    }

    @Test
    void getMissingProjectReturns404() throws Exception {
        when(projectService.getProject(999L, 1L)).thenThrow(new NotFoundException("Projekt nie istnieje"));

        mockMvc.perform(get("/api/projects/999")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Projekt nie istnieje"));
    }
}
