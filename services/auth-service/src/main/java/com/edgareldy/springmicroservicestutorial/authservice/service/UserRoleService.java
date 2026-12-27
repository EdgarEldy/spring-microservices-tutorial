package com.edgareldy.springmicroservicestutorial.authservice.service;

import com.edgareldy.springmicroservicestutorial.authservice.dto.user.UserResponse;

/**
 * Grants and revokes the roles of a user account.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
public interface UserRoleService {

    UserResponse assign(Long userId, Long roleId);

    UserResponse revoke(Long userId, Long roleId);
}
