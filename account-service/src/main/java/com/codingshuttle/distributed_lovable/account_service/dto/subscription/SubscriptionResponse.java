package com.codingshuttle.distributed_lovable.account_service.dto.subscription;

import com.codingshuttle.distributed_lovable.common_lib.dto.PlanDto;
import com.codingshuttle.distributed_lovable.common_lib.enums.SubscriptionStatus;

import java.time.Instant;

public record SubscriptionResponse(
        PlanDto plan,
        SubscriptionStatus status,
        Instant currentPeriodEnd
//        Long tokenUsedThisCycle
) {
}
