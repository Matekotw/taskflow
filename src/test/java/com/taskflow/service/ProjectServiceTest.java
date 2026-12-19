package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.entity.Project;
import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;
import com.taskflow.entity.User;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectAccessService projectAccessService;

    @InjectMocks
    private ProjectService projectService;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(owner, "id", 1L);
    }

    @Test
    void createProjectSavesProjectAndOwnerMembership() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        ProjectResponse response = projectService.createProject(new ProjectRequest("Projekt", "Opis"), 1L);

        verify(projectRepository).save(any(Project.class));
        ArgumentCaptor<ProjectMember> savedMember = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepository).save(savedMember.capture());
        assertEquals(ProjectRole.OWNER, savedMember.getValue().getRole());
        assertSame(owner, savedMember.getValue().getUser());
        assertEquals("Projekt", response.name());
        assertEquals(1L, response.ownerId());
    }

    @Test
    void createProjectThrowsWhenUserDoesNotExist() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> projectService.createProject(new ProjectRequest("Projekt", null), 1L));
        verify(projectRepository, never()).save(any());
    }

    @Test
    void getMyProjectsReturnsProjectsWhereUserIsMember() {
        Project first = new Project("Pierwszy", null, owner);
        Project second = new Project("Drugi", null, owner);
        when(projectRepository.findAllByMemberUserId(1L)).thenReturn(List.of(first, second));

        List<ProjectResponse> result = projectService.getMyProjects(1L);

        assertEquals(2, result.size());
        assertEquals("Pierwszy", result.get(0).name());
    }

    @Test
    void updateProjectChangesNameAndDescription() {
        Project project = new Project("Stara nazwa", "Stary opis", owner);
        when(projectAccessService.getProjectForOwner(10L, 1L)).thenReturn(project);

        ProjectResponse response = projectService.updateProject(10L, new ProjectRequest("Nowa nazwa", "Nowy opis"), 1L);

        assertEquals("Nowa nazwa", project.getName());
        assertEquals("Nowy opis", project.getDescription());
        assertEquals("Nowa nazwa", response.name());
    }

    @Test
    void deleteProjectDeletesProjectForOwner() {
        Project project = new Project("Projekt", null, owner);
        when(projectAccessService.getProjectForOwner(10L, 1L)).thenReturn(project);

        projectService.deleteProject(10L, 1L);

        verify(projectRepository).delete(project);
    }

    @Test
    void deleteProjectDoesNothingWhenUserIsNotOwner() {
        when(projectAccessService.getProjectForOwner(10L, 2L))
                .thenThrow(new ForbiddenException("Tylko właściciel może wykonać tę operację"));

        assertThrows(ForbiddenException.class, () -> projectService.deleteProject(10L, 2L));
        verify(projectRepository, never()).delete(any());
    }
}
