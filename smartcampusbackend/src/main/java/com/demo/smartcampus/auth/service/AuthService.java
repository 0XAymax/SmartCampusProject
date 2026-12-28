package com.demo.smartcampus.auth.service;

import com.demo.smartcampus.auth.dto.LoginRequest;
import com.demo.smartcampus.auth.dto.LoginResponse;
import com.demo.smartcampus.common.util.EmailNormalizer;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = EmailNormalizer.normalize(request.getEmail());
        User user = userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .filter(candidate -> passwordEncoder.matches(request.getPassword(), candidate.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        return new LoginResponse(jwtService.generateToken(user), jwtService.getExpirationMs());
    }

    @Transactional(readOnly = true)
    public void logout(String token) {
        jwtService.revokeToken(token);
    }

}
