package com.contactpia.admin;

import com.contactpia.admin.dto.AdminUserResponse;
import com.contactpia.common.exception.ResourceNotFoundException;
import com.contactpia.user.Role;
import com.contactpia.user.User;
import com.contactpia.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;

    public AdminService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(AdminUserResponse::from);
    }

    public AdminUserResponse setLocked(UUID userId, boolean locked) {
        User user = find(userId);
        if (locked) {
            user.setLockedUntil(Instant.now().plus(365, ChronoUnit.DAYS));
            user.setEnabled(false);
        } else {
            user.setLockedUntil(null);
            user.setEnabled(true);
        }
        return AdminUserResponse.from(userRepository.save(user));
    }

    public AdminUserResponse changeRole(UUID userId, Role role) {
        User user = find(userId);
        user.setRole(role);
        return AdminUserResponse.from(userRepository.save(user));
    }

    private User find(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
