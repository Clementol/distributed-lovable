package com.codingshuttle.distributed_lovable.common_lib.enums;
import lombok.Getter;

import java.util.Set;

import static com.codingshuttle.distributed_lovable.common_lib.enums.ProjectPermission.*;

@Getter
public enum ProjectRole {
    EDITOR(VIEW, EDIT, DELETE, VIEW_MEMBERS),
    VIEWER(VIEW, VIEW_MEMBERS),
    OWNER(VIEW, EDIT, DELETE, MANAGE_MEMBERS, VIEW_MEMBERS);

    private final Set<ProjectPermission> permissions;

    ProjectRole(ProjectPermission... permissions) {
        this.permissions = Set.of(permissions);
    }

}
