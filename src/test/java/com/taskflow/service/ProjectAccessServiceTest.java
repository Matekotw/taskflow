package com.taskflow.service;

import com.taskflow.entity.Project;
import com.taskflow.entity.User;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectAccessServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @InjectMocks
    private ProjectAccessService projectAccessService;

    private Project project;

    @BeforeEach
    void setUp() {
        User owner = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(owner, "id", 1L);
        project = new Project("Projekt", null, owner);
        ReflectionTestUtils.setField(project, "id", 10L);
    }

    @Test
    void getProjectForMemberThrowsWhenProjectDoesNotExist() {
        when(projectRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> projectAccessService.getProjectForMember(10L, 1L));
    }

    @Test
    void getProjectForMemberThrowsWhenUserIsNotMember() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> projectAccessService.getProjectForMember(10L, 2L));
    }

    @Test
    void getProjectForMemberReturnsProjectForMember() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);

        assertSame(project, projectAccessService.getProjectForMember(10L, 2L));
    }

    @Test
    void getProjectForOwnerThrowsWhenUserIsNotOwner() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThrows(ForbiddenException.class, () -> projectAccessService.getProjectForOwner(10L, 2L));
    }

    @Test
    void getProjectForOwnerReturnsProjectForOwner() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertSame(project, projectAccessService.getProjectForOwner(10L, 1L));
    }
}
