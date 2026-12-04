package com.codingshuttle.distributed_lovable.workspace_service.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRequest(
        @Size(min = 4, message = "Should have a min length of 4 and max length of 10") @NotBlank() String name) {
}
