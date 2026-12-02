package com.codingshuttle.distributed_lovable.account_service.service;

import com.codingshuttle.distributed_lovable.account_service.dto.auth.UserProfileResponse;
import org.springframework.stereotype.Service;

@Service
public interface UserService {
    UserProfileResponse getProfile(Long userId);
}
