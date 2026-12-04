package com.codingshuttle.distributed_lovable.intelligence_service.client;

import com.codingshuttle.distributed_lovable.common_lib.dto.FileTreeDto;
import com.codingshuttle.distributed_lovable.common_lib.enums.ProjectPermission;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "workspace-service", path = "/workspace", url = "${WORKSPACE_SERVICE_URI:}")
public interface WorkspaceClient {
    @GetMapping("/internal/v1/projects/{projectId}/files/tree")
    FileTreeDto getFileTree(@PathVariable("projectId") Long projectId, @RequestHeader("Authorization") String authorization);

    @GetMapping("/internal/v1/projects/{projectId}/files/content")
    String getFileContent(@PathVariable("projectId") Long projectId, @RequestParam("path") String path, @RequestHeader("Authorization") String authorization);

    @GetMapping("/internal/v1/projects/{projectId}/permissions/check")
    boolean checkPermission(@PathVariable("projectId") Long projectId, @RequestParam ProjectPermission permission);

}
