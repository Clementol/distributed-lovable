package com.codingshuttle.distributed_lovable.workspace_service.controller;

import com.codingshuttle.distributed_lovable.common_lib.dto.FileTreeDto;
import com.codingshuttle.distributed_lovable.workspace_service.dto.project.FileContentResponse;
import com.codingshuttle.distributed_lovable.workspace_service.service.ProjectFileService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequestMapping("/projects/{projectId}/files")
public class FileController {
    ProjectFileService fileService;

    @GetMapping
    public ResponseEntity<FileTreeDto> getFileTree(@PathVariable Long projectId) {
        return ResponseEntity.ok(fileService.getFileTree(projectId));
    }

    @GetMapping("/content") // src/hooks/ApiHook.tsx
    public ResponseEntity<String> getFileTree(
            @PathVariable Long projectId,
            @RequestParam String path
    ) {

        return ResponseEntity.ok(fileService.getFileContent(projectId, path));
    }
}
