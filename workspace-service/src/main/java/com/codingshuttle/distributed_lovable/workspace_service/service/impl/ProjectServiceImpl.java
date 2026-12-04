package com.codingshuttle.distributed_lovable.workspace_service.service.impl;


import com.codingshuttle.distributed_lovable.common_lib.dto.PlanDto;
import com.codingshuttle.distributed_lovable.common_lib.enums.ProjectPermission;
import com.codingshuttle.distributed_lovable.common_lib.enums.ProjectRole;
import com.codingshuttle.distributed_lovable.common_lib.error.BadRequestException;
import com.codingshuttle.distributed_lovable.common_lib.error.ResourceNotFoundException;
import com.codingshuttle.distributed_lovable.common_lib.security.AuthUtil;
import com.codingshuttle.distributed_lovable.workspace_service.client.AccountClient;
import com.codingshuttle.distributed_lovable.workspace_service.dto.project.ProjectRequest;
import com.codingshuttle.distributed_lovable.workspace_service.dto.project.ProjectResponse;
import com.codingshuttle.distributed_lovable.workspace_service.dto.project.ProjectSummaryResponse;
import com.codingshuttle.distributed_lovable.workspace_service.entity.Project;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProjectMember;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProjectMemberId;
import com.codingshuttle.distributed_lovable.workspace_service.mapper.ProjectMapper;
import com.codingshuttle.distributed_lovable.workspace_service.repository.ProjectMemberRepository;
import com.codingshuttle.distributed_lovable.workspace_service.repository.ProjectRepository;
import com.codingshuttle.distributed_lovable.workspace_service.security.SecurityExpressions;
import com.codingshuttle.distributed_lovable.workspace_service.service.ProjectService;
import com.codingshuttle.distributed_lovable.workspace_service.service.ProjectTemplateService;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;


@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional
public class ProjectServiceImpl implements ProjectService {

    ProjectRepository projectRepository;
    ProjectMemberRepository projectMemberRepository;
    ProjectMapper projectMapper;
    AuthUtil authUtil;
    ProjectTemplateService projectTemplateService;
    AccountClient accountClient;
    SecurityExpressions securityExpressions;

    @Override
    public List<ProjectSummaryResponse> getUserProjects() {
        Long userId = authUtil.getCurrentUser();
        var projectsWithRoles = projectRepository.findAllAccessibleByUser(userId);
        return projectsWithRoles.stream()
                .map(p -> projectMapper.toProjectSummaryResponse(p.getProject(), p.getRole()))
                .toList();

    }

    @Override
    @PreAuthorize("@security.canViewProject(#projectId)")
    public ProjectSummaryResponse getUserProjectById(Long projectId) {
        Long userId = authUtil.getCurrentUser();
//        Project project = getAccessibleProjectById(projectId, userId);
        var projectWithRole = projectRepository.findAllAccessibleByProjectIdWithRole(projectId, userId)
                .orElseThrow(() -> new BadRequestException("Project Not Found"));
        return projectMapper.toProjectSummaryResponse(projectWithRole.getProject(), projectWithRole.getRole());
    }

    @Override
    public ProjectResponse crateProject(ProjectRequest request) {
        Long userId = authUtil.getCurrentUser();


//        accountClient.getCurrentSubscribedPlanByUser();
        if (!canCreateNewProject()) {
            throw new BadRequestException("Upgrade to create new project");
        }

        Project project = Project.builder()
                .name(request.name())
                .isPublic(false)
                .build();
        project = projectRepository.save(project);
        ProjectMemberId projectMemberId = new ProjectMemberId(project.getId(), userId);
        ProjectMember projectMember = ProjectMember.builder()
                .id(projectMemberId)
                .role(ProjectRole.OWNER)
                .acceptedAt(Instant.now())
                .invitedAt(Instant.now())
                .project(project)
                .build();
        projectMemberRepository.save(projectMember);
        projectTemplateService.initializeProjectFromTemplate(project.getId());
        return projectMapper.toProjectResponse(project);
    }

    @Override
    @PreAuthorize("@security.canEditProject(#projectId)")
    public ProjectResponse updateProject(Long projectId, ProjectRequest request) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);

        project.setName(request.name());
        project = projectRepository.save(project);
        return projectMapper.toProjectResponse(project);
    }

    @Override
    @PreAuthorize("@security.canDeleteProject(#projectId)")
    public void softDelete(Long projectId) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);

        project.setDeletedAt(Instant.now());
        projectRepository.save(project);
    }

    @Override
    public boolean hasPermission(Long projectId, ProjectPermission permission) {
        return securityExpressions.hasPermission(projectId, permission);
    }

    private Project getAccessibleProjectById(Long id, Long userId) {
        return projectRepository.findAllAccessibleByProjectId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id.toString()));
    }

    private boolean canCreateNewProject() {
        Long userId = authUtil.getCurrentUser();
        if (userId == null) return false;

        PlanDto planDto = accountClient.getCurrentSubscribedPlanByUser();
        if (planDto == null) throw new BadRequestException("You have no Plan");
        int maxAllowed = planDto.maxProjects();
        int ownedCount = projectMemberRepository.countProjectOwnedByUser(userId);
        return ownedCount < maxAllowed;
    }
}
