package com.edgareldy.springmicroservicestutorial.authservice.config;

import com.edgareldy.springmicroservicestutorial.authservice.entity.Role;
import com.edgareldy.springmicroservicestutorial.authservice.entity.User;
import com.edgareldy.springmicroservicestutorial.authservice.repository.RoleRepository;
import com.edgareldy.springmicroservicestutorial.authservice.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Set;

/**
 * Makes sure the {@code ADMIN} and {@code USER} roles exist, then creates the first administrator from {@code BOOTSTRAP_ADMIN_EMAIL} and
 * {@code BOOTSTRAP_ADMIN_PASSWORD}. Does nothing when either is missing, or when
 * an account with that e-mail already exists: an existing account is never promoted
 * nor has its password replaced.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@Slf4j
@Component
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminBootstrap(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
            @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role admin = ensureRole("ADMIN");
        ensureRole("USER");
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)
                || userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        userRepository.save(User.builder()
                .firstName("Admin")
                .lastName("Admin")
                .email(email)
                .password(passwordEncoder.encode(password))
                .enabled(true)
                .accountLocked(false)
                .roles(new HashSet<>(Set.of(admin)))
                .build());
        log.info("Initial administrator created");
    }

    private Role ensureRole(String name) {
        return roleRepository.findByRoleNameIgnoreCase(name)
                .orElseGet(() -> roleRepository.save(Role.builder().roleName(name).build()));
    }
}
