package com.taskflow.service;

import com.taskflow.dto.ProjectRequest;
import com.taskflow.dto.ProjectResponse;
import com.taskflow.entity.Project;
import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;
import com.taskflow.entity.User;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService projectAccessService;

    public ProjectService(ProjectRepository projectRepository,
                          ProjectMemberRepository projectMemberRepository,
                          UserRepository userRepository,
                          ProjectAccessService projectAccessService) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.projectAccessService = projectAccessService;
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request, Long userId) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Użytkownik nie istnieje"));

        Project project = new Project(request.name(), request.description(), owner);
        projectRepository.save(project);
        projectMemberRepository.save(new ProjectMember(project, owner, ProjectRole.OWNER));

        return ProjectResponse.from(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getMyProjects(Long userId) {
        List<ProjectResponse> result = new ArrayList<>();
        for (Project project : projectRepository.findAllByMemberUserId(userId)) {
            result.add(ProjectResponse.from(project));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long projectId, Long userId) {
        Project project = projectAccessService.getProjectForMember(projectId, userId);
        return ProjectResponse.from(project);
    }

    @Transactional
    public ProjectResponse updateProject(Long projectId, ProjectRequest request, Long userId) {
        Project project = projectAccessService.getProjectForOwner(projectId, userId);

        project.setName(request.name());
        project.setDescription(request.description());

        return ProjectResponse.from(project);
    }

    @Transactional
    public void deleteProject(Long projectId, Long userId) {
        Project project = projectAccessService.getProjectForOwner(projectId, userId);
        projectRepository.delete(project);
    }
}
