package com.codingshuttle.distributed_lovable.workspace_service.mapper;

import com.codingshuttle.distributed_lovable.workspace_service.dto.member.MemberResponse;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProjectMember;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjectMemberMapper {

//    @Mapping(source = "id", target = "userId")
//    @Mapping(target = "role", constant = "OWNER")
//    MemberResponse toProjectMemberResponseFromOwner(User owner);

    @Mapping(source = "id.userId", target = "userId")
//    @Mapping(source = "user.username", target = "username")
//    @Mapping(source = "user.name", target = "name")
    MemberResponse toProjectMemberResponseFromMember(ProjectMember projectMember);
}
