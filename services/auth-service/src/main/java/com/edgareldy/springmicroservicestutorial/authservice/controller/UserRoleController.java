package com.edgareldy.springmicroservicestutorial.authservice.controller;

import com.edgareldy.springmicroservicestutorial.commonlib.dto.ApiResponse;
import com.edgareldy.springmicroservicestutorial.authservice.dto.user.UserResponse;
import com.edgareldy.springmicroservicestutorial.authservice.service.UserRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes {@code /api/v1/users/{userId}/roles}, restricted to administrators.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@RestController
@RequestMapping("/api/v1/users/{userId}/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User roles", description = "Role assignment, ADMIN only")
public class UserRoleController {

    private final UserRoleService userRoleService;

    @Operation(summary = "Assign a role to a user")
    @PostMapping("/{roleId}")
    public ResponseEntity<ApiResponse<UserResponse>> assign(@PathVariable Long userId, @PathVariable Long roleId) {
        return ResponseEntity.ok(ApiResponse.success(userRoleService.assign(userId, roleId), "Role assigned"));
    }

    @Operation(summary = "Revoke a role from a user")
    @DeleteMapping("/{roleId}")
    public ResponseEntity<ApiResponse<UserResponse>> revoke(@PathVariable Long userId, @PathVariable Long roleId) {
        return ResponseEntity.ok(ApiResponse.success(userRoleService.revoke(userId, roleId), "Role revoked"));
    }
}
