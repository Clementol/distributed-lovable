package com.codingshuttle.distributed_lovable.workspace_service.service;

import com.codingshuttle.distributed_lovable.workspace_service.dto.member.InviteMemberRequest;
import com.codingshuttle.distributed_lovable.workspace_service.dto.member.MemberResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface ProjectMemberService {
    List<MemberResponse> getProjectMember(Long projectId);

    MemberResponse inviteMember(Long projectId, InviteMemberRequest request);

    MemberResponse updateMemberRole(Long projectId, Long memberId, InviteMemberRequest request);

    void removeProjectMember(Long projectId, Long memberId);
}
