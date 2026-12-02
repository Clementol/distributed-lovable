package com.codingshuttle.distributed_lovable.account_service.mapper;


import com.codingshuttle.distributed_lovable.account_service.dto.subscription.SubscriptionResponse;
import com.codingshuttle.distributed_lovable.account_service.entity.Plan;
import com.codingshuttle.distributed_lovable.account_service.entity.Subscription;
import com.codingshuttle.distributed_lovable.common_lib.dto.PlanDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SubscriptionMapper {

//    @Mapping(target = "status", expression = "java(subscription.getStatus() != null ? subscription.getStatus().name() : null)")
    @Mapping(target = "plan", source = "plan")
    SubscriptionResponse toSubscriptionResponse(Subscription subscription);

    PlanDto toPlanResponse(Plan plan);
}
