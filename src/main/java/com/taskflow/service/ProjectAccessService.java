package com.taskflow.service;

import com.taskflow.entity.Project;
import com.taskflow.exception.ForbiddenException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
public class ProjectAccessService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectAccessService(ProjectRepository projectRepository,
                                ProjectMemberRepository projectMemberRepository) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    public Project getProjectForMember(Long projectId, Long userId) {
        Project project = findProject(projectId);
        checkMember(projectId, userId);
        return project;
    }

    public Project getProjectForOwner(Long projectId, Long userId) {
        Project project = findProject(projectId);
        if (!project.getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Tylko właściciel może wykonać tę operację");
        }
        return project;
    }

    public void checkMember(Long projectId, Long userId) {
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new ForbiddenException("Brak dostępu do projektu");
        }
    }

    private Project findProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Projekt nie istnieje"));
    }
}
