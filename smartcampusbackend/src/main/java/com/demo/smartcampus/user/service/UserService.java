package com.demo.smartcampus.user.service;

import com.demo.smartcampus.common.exception.DuplicateEmailException;
import com.demo.smartcampus.club.ClubRepository;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.common.util.EmailNormalizer;
import com.demo.smartcampus.student.Enrolment;
import com.demo.smartcampus.student.MassarCode;
import com.demo.smartcampus.user.dto.ChangePasswordRequest;
import com.demo.smartcampus.user.dto.CreateAdministratorRequest;
import com.demo.smartcampus.user.dto.CreateUserRequest;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ClubRepository clubs;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, ClubRepository clubs) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clubs = clubs;
    }

    public Optional<User> findById(UUID id) {
        return userRepository.findById(id);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(EmailNormalizer.normalize(email));
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(EmailNormalizer.normalize(email));
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional
    public User createUser(CreateUserRequest request, UserRole creatorRole) {
        if (creatorRole != UserRole.ADMINISTRATOR && creatorRole != UserRole.SUPERADMIN) {
            throw new AccessDeniedException("Only administrators can create user accounts");
        }
        if (request.getRole() != UserRole.STUDENT && request.getRole() != UserRole.TEACHER) {
            throw new IllegalArgumentException("Administrators can create STUDENT or TEACHER accounts");
        }
        if (request.isClubManager()) {
            throw new IllegalArgumentException("Assign club managers through club management");
        }
        boolean hasAnyStudies = request.getMassarCode() != null || request.getProgramme() != null || request.getStudyYear() != null;
        if (request.getRole() == UserRole.TEACHER && hasAnyStudies) {
            throw new IllegalArgumentException("Only students have a Massar code, a programme and a year");
        }
        if (request.getRole() == UserRole.STUDENT && (request.getMassarCode() == null || request.getProgramme() == null
                || request.getStudyYear() == null)) {
            throw new IllegalArgumentException("A student needs a Massar code, a programme and a year");
        }
        return createAccount(
                request.getFullName(),
                request.getEmail(),
                request.getTemporaryPassword(),
                request.getRole(),
                request
        );
    }

    @Transactional
    public User createAdministrator(CreateAdministratorRequest request) {
        return createAccount(
                request.getFullName(),
                request.getEmail(),
                request.getTemporaryPassword(),
                UserRole.ADMINISTRATOR,
                null
        );
    }

    @Transactional
    public User assignRole(UUID id, UserRole role, UserRole actorRole) {
        if (role == null || role == UserRole.PENDING || role == UserRole.SUPERADMIN) {
            throw new IllegalArgumentException("Role must be STUDENT, TEACHER, or ADMINISTRATOR");
        }
        User user = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        assertCanManage(actorRole, user);
        if (actorRole != UserRole.SUPERADMIN && role == UserRole.ADMINISTRATOR) {
            throw new AccessDeniedException("Only a superadmin can assign the ADMINISTRATOR role");
        }
        if (role != UserRole.STUDENT && clubs.existsByManagerId(id)) {
            throw new ReservationConflictException("Remove this student's club assignments before changing their role");
        }
        if (role != UserRole.STUDENT) {
            if (user.getEnrolment() != Enrolment.ENROLLED) {
                throw new ReservationConflictException("Re-enrol this student before changing their role");
            }
            user.setStudies(null, null, null);
        }
        user.setRole(role);
        return userRepository.save(user);
    }

    @Transactional
    public User setEnabled(UUID id, boolean enabled, UserRole actorRole) {
        User user = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        assertCanManage(actorRole, user);
        if (enabled && user.getEnrolment() != Enrolment.ENROLLED) {
            throw new ReservationConflictException("Change the enrolment of this student to give access back");
        }
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
    }

    @Transactional
    public void deleteOwnAccount(String email) {
        User user = userRepository.findByEmail(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
        userRepository.delete(user);
    }

    @Transactional
    public User save(User user) {
        return userRepository.save(user);
    }

    private User createAccount(
            String fullName,
            String email,
            String temporaryPassword,
            UserRole role,
            CreateUserRequest studies
    ) {
        String normalizedEmail = EmailNormalizer.normalize(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException("Email is already registered: " + normalizedEmail);
        }

        User user = new User(
                fullName.trim(),
                normalizedEmail,
                passwordEncoder.encode(temporaryPassword),
                role
        );
        if (role == UserRole.STUDENT) {
            String code = MassarCode.normalize(studies.getMassarCode());
            if (userRepository.existsByMassarCode(code)) {
                throw new ReservationConflictException("Massar code is already used: " + code);
            }
            user.setStudies(code, studies.getProgramme(), studies.getStudyYear());
        }
        user.setMustChangePassword(true);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateEmailException("Email is already registered: " + normalizedEmail, ex);
        }
    }

    private void assertCanManage(UserRole actorRole, User target) {
        if (actorRole != UserRole.SUPERADMIN
                && (target.getRole() == UserRole.ADMINISTRATOR || target.getRole() == UserRole.SUPERADMIN)) {
            throw new AccessDeniedException("Only a superadmin can manage administrator accounts");
        }
    }
}
