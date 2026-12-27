package com.edgareldy.springmicroservicestutorial.authservice.service.impl;

import com.edgareldy.springmicroservicestutorial.authservice.entity.Role;
import com.edgareldy.springmicroservicestutorial.authservice.entity.User;
import com.edgareldy.springmicroservicestutorial.authservice.service.RoleService;
import com.edgareldy.springmicroservicestutorial.authservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Mockito unit tests for {@link UserRoleServiceImpl}: a role is added to, then removed from,
 * the user's role set.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@ExtendWith(MockitoExtension.class)
class UserRoleServiceImplTest {

    @Mock
    private UserService userService;

    @Mock
    private RoleService roleService;

    @InjectMocks
    private UserRoleServiceImpl userRoleService;

    private final Role admin = Role.builder().id(1L).roleName("ADMIN").build();

    @Test
    void _01_ShouldAddTheRole_WhenItIsAssigned() {
        User user = User.builder().id(7L).roles(new HashSet<>()).build();
        when(userService.findById(7L)).thenReturn(user);
        when(roleService.findById(1L)).thenReturn(admin);

        userRoleService.assign(7L, 1L);

        assertThat(user.getRoles()).containsExactly(admin);
    }

    @Test
    void _02_ShouldRemoveTheRole_WhenItIsRevoked() {
        User user = User.builder().id(7L).roles(new HashSet<>(Set.of(admin))).build();
        when(userService.findById(7L)).thenReturn(user);
        when(roleService.findById(1L)).thenReturn(admin);

        userRoleService.revoke(7L, 1L);

        assertThat(user.getRoles()).isEmpty();
    }
}
