package com.taskflow.service;

import com.taskflow.dto.AddMemberRequest;
import com.taskflow.dto.MemberResponse;
import com.taskflow.entity.Project;
import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;
import com.taskflow.entity.Task;
import com.taskflow.entity.User;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ConflictException;
import com.taskflow.exception.NotFoundException;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectAccessService projectAccessService;

    public ProjectMemberService(ProjectMemberRepository projectMemberRepository,
                                UserRepository userRepository,
                                TaskRepository taskRepository,
                                ProjectAccessService projectAccessService) {
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.projectAccessService = projectAccessService;
    }

    @Transactional
    public MemberResponse addMember(Long projectId, AddMemberRequest request, Long userId) {
        Project project = projectAccessService.getProjectForOwner(projectId, userId);

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new NotFoundException("Użytkownik nie istnieje"));

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
            throw new ConflictException("Użytkownik jest już członkiem projektu");
        }

        ProjectMember member = new ProjectMember(project, user, ProjectRole.MEMBER);
        projectMemberRepository.save(member);

        return MemberResponse.from(member);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getMembers(Long projectId, Long userId) {
        projectAccessService.getProjectForMember(projectId, userId);

        List<MemberResponse> result = new ArrayList<>();
        for (ProjectMember member : projectMemberRepository.findAllByProjectIdWithUser(projectId)) {
            result.add(MemberResponse.from(member));
        }
        return result;
    }

    @Transactional
    public void removeMember(Long projectId, Long memberUserId, Long userId) {
        Project project = projectAccessService.getProjectForOwner(projectId, userId);

        if (project.getOwner().getId().equals(memberUserId)) {
            throw new BadRequestException("Nie można usunąć właściciela projektu");
        }

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, memberUserId)
                .orElseThrow(() -> new NotFoundException("Użytkownik nie jest członkiem projektu"));

        for (Task task : taskRepository.findByProjectIdAndAssignedUserId(projectId, memberUserId)) {
            task.setAssignedUser(null);
        }

        projectMemberRepository.delete(member);
    }
}
