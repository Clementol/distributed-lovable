package com.codingshuttle.distributed_lovable.intelligence_service.security;

import com.codingshuttle.distributed_lovable.common_lib.enums.ProjectPermission;
import com.codingshuttle.distributed_lovable.common_lib.security.AuthUtil;
import com.codingshuttle.distributed_lovable.intelligence_service.client.WorkspaceClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.security.auth.login.CredentialExpiredException;

@Slf4j
@Service("security")
@RequiredArgsConstructor
public class SecurityExpressions {

    private final AuthUtil authUtil;
    private final WorkspaceClient workspaceClient;

    public boolean hasPermission(Long projectId, ProjectPermission projectPermission) throws CredentialExpiredException {
        try {

            return workspaceClient.checkPermission(projectId, projectPermission);
        } catch (FeignException.Unauthorized e) {
            log.warn("Token expired or invalid during permission check for project: {}", projectId);
            throw new CredentialExpiredException("JWT token is expired or invalid");
        } catch (FeignException e) {
            log.error("Workspace-service failed during permission check: {}", e.getMessage());
           return false;
        }
    }

    public boolean canViewProject(Long projectId) throws CredentialExpiredException {
        return hasPermission(projectId, ProjectPermission.VIEW);

    }

    public boolean canEditProject(Long projectId) throws CredentialExpiredException {
        System.out.println("Permission => " +hasPermission(projectId, ProjectPermission.EDIT));
        return hasPermission(projectId, ProjectPermission.EDIT);
    }

    public boolean canDeleteProject(Long projectId) throws CredentialExpiredException {
        return hasPermission(projectId, ProjectPermission.VIEW_MEMBERS);
    }

    public boolean canViewMembers(Long projectId) throws CredentialExpiredException {
        return hasPermission(projectId, ProjectPermission.VIEW_MEMBERS);
    }

    public boolean canManageMembers(Long projectId) throws CredentialExpiredException {
        return hasPermission(projectId, ProjectPermission.MANAGE_MEMBERS);
    }
}
