package com.demo.smartcampus.user.service;

import com.demo.smartcampus.common.util.EmailNormalizer;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SuperadminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperadminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String fullName;
    private final String email;
    private final String password;

    public SuperadminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${bootstrap.superadmin.name:}") String fullName,
            @Value("${bootstrap.superadmin.email:}") String email,
            @Value("${bootstrap.superadmin.password:}") String password
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean noValuesConfigured = fullName.isBlank() && email.isBlank() && password.isBlank();
        if (noValuesConfigured) {
            log.warn("No bootstrap superadmin configured; management accounts must be provisioned before use");
            return;
        }
        if (fullName.isBlank() || email.isBlank() || password.length() < 8 || password.length() > 72) {
            throw new IllegalStateException(
                    "Configure bootstrap.superadmin.name, email, and a password between 8 and 72 characters"
            );
        }

        String normalizedEmail = EmailNormalizer.normalize(email);
        var existing = userRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            if (existing.get().getRole() != UserRole.SUPERADMIN) {
                throw new IllegalStateException("Bootstrap email is already assigned to a non-superadmin account");
            }
            return;
        }

        User superadmin = new User(
                fullName.trim(),
                normalizedEmail,
                passwordEncoder.encode(password),
                UserRole.SUPERADMIN
        );
        superadmin.setMustChangePassword(true);
        userRepository.saveAndFlush(superadmin);
        log.info("Bootstrap superadmin account created");
    }
}
