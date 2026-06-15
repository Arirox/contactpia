package com.contactpia.admin;

import com.contactpia.admin.dto.AdminUserResponse;
import com.contactpia.admin.dto.UpdateRoleRequest;
import com.contactpia.common.dto.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.function.Function;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public PagedResponse<AdminUserResponse> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AdminUserResponse> result = adminService.listUsers(
                PageRequest.of(Math.max(page, 0), safeSize,
                        Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.from(result, Function.identity());
    }

    @PatchMapping("/users/{id}/lock")
    public AdminUserResponse setLocked(@PathVariable UUID id,
                                       @RequestParam boolean locked) {
        return adminService.setLocked(id, locked);
    }

    @PatchMapping("/users/{id}/role")
    public AdminUserResponse changeRole(@PathVariable UUID id,
                                        @Valid @RequestBody UpdateRoleRequest request) {
        return adminService.changeRole(id, request.role());
    }
}
