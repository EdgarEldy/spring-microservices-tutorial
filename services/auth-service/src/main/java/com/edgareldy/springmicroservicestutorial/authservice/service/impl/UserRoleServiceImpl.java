package com.edgareldy.springmicroservicestutorial.authservice.service.impl;

import com.edgareldy.springmicroservicestutorial.authservice.dto.user.UserResponse;
import com.edgareldy.springmicroservicestutorial.authservice.entity.Role;
import com.edgareldy.springmicroservicestutorial.authservice.entity.User;
import com.edgareldy.springmicroservicestutorial.authservice.service.RoleService;
import com.edgareldy.springmicroservicestutorial.authservice.service.UserRoleService;
import com.edgareldy.springmicroservicestutorial.authservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Changes take effect at the user's next login, when a new JWT is issued.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@Service
@RequiredArgsConstructor
public class UserRoleServiceImpl implements UserRoleService {

    private final UserService userService;
    private final RoleService roleService;

    @Override
    @Transactional
    public UserResponse assign(Long userId, Long roleId) {
        User user = userService.findById(userId);
        Role role = roleService.findById(roleId);
        user.getRoles().add(role);
        return userService.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse revoke(Long userId, Long roleId) {
        User user = userService.findById(userId);
        Role role = roleService.findById(roleId);
        user.getRoles().remove(role);
        return userService.toResponse(user);
    }
}
