package com.codingshuttle.distributed_lovable.account_service.dto.subscription;

public record UsageTodayResponse(
        int tokenUsed,
        int tokensLimit,
        int previewRunning,
        int previewLimit
) {
}
