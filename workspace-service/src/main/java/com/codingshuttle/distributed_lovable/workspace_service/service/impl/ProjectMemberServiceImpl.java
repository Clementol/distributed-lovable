package com.codingshuttle.distributed_lovable.workspace_service.service.impl;


import com.codingshuttle.distributed_lovable.common_lib.dto.UserDto;
import com.codingshuttle.distributed_lovable.common_lib.error.ResourceNotFoundException;
import com.codingshuttle.distributed_lovable.common_lib.security.AuthUtil;
import com.codingshuttle.distributed_lovable.workspace_service.client.AccountClient;
import com.codingshuttle.distributed_lovable.workspace_service.dto.member.InviteMemberRequest;
import com.codingshuttle.distributed_lovable.workspace_service.dto.member.MemberResponse;
import com.codingshuttle.distributed_lovable.workspace_service.entity.Project;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProjectMember;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProjectMemberId;
import com.codingshuttle.distributed_lovable.workspace_service.mapper.ProjectMemberMapper;
import com.codingshuttle.distributed_lovable.workspace_service.repository.ProjectMemberRepository;
import com.codingshuttle.distributed_lovable.workspace_service.repository.ProjectRepository;
import com.codingshuttle.distributed_lovable.workspace_service.service.ProjectMemberService;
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
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@Transactional
public class ProjectMemberServiceImpl implements ProjectMemberService {

    ProjectMemberRepository projectMemberRepository;
    ProjectRepository projectRepository;
    ProjectMemberMapper projectMemberMapper;
    AuthUtil authUtil;
    AccountClient accountClient;

    @Override
    @PreAuthorize("@security.canViewMembers(#projectId)")
    public List<MemberResponse> getProjectMember(Long projectId) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);

       return projectMemberRepository.findById_ProjectId(projectId)
                .stream()
                .map(projectMemberMapper::toProjectMemberResponseFromMember)
                .toList();
    }

    @Override
    @PreAuthorize("@security.canManageMembers(#projectId)")
    public MemberResponse inviteMember(Long projectId, InviteMemberRequest request) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);

//        User invitee = userRepository.findUserByUsername(request.username()).orElseThrow();
        UserDto invitee = accountClient.getUserByEmail(request.username())
                .orElseThrow(
                        () -> new ResourceNotFoundException("User", request.username())
                );

        if (invitee.id().equals(userId)) {
            throw new RuntimeException("Not Allowed to Invite Yourself");
        }

        ProjectMemberId projectMemberId = new ProjectMemberId(projectId, invitee.id());
        if (projectMemberRepository.existsById(projectMemberId)) {
            throw new RuntimeException("Project Member already exists");
        }

        ProjectMember member = ProjectMember.builder()
                .id(projectMemberId)
                .project(project)
                .role(request.role())
                .invitedAt(Instant.now())
                .build();
        projectMemberRepository.save(member);
        return projectMemberMapper.toProjectMemberResponseFromMember(member);
    }

    @Override
    @PreAuthorize("@security.canManageMembers(#projectId)")
    public MemberResponse updateMemberRole(Long projectId, Long memberId, InviteMemberRequest request) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);


        ProjectMemberId projectMemberId = new ProjectMemberId(projectId, memberId);
        ProjectMember projectMember = projectMemberRepository.findById(projectMemberId).orElseThrow();
        projectMember.setRole(request.role());
        projectMemberRepository.save(projectMember);
        return projectMemberMapper.toProjectMemberResponseFromMember(projectMember);
    }

    @Override
    @PreAuthorize("@security.canManageMembers(#projectId)")
    public void removeProjectMember(Long projectId, Long memberId) {
        Long userId = authUtil.getCurrentUser();
        Project project = getAccessibleProjectById(projectId, userId);

        ProjectMemberId projectMemberId = new ProjectMemberId(projectId, memberId);
        if (!projectMemberRepository.existsById(projectMemberId)) {
            throw new RuntimeException("Project Member not found");
        }
    }

    private Project getAccessibleProjectById(Long id, Long userId) {
        return projectRepository.findAllAccessibleByProjectId(id, userId).orElseThrow();
    }
}
