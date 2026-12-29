package com.demo.smartcampus.user.dto;

import com.demo.smartcampus.student.Enrolment;
import com.demo.smartcampus.student.Programme;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;

import java.time.Instant;
import java.util.UUID;

public class UserResponse {

    private UUID id;
    private String fullName;
    private String email;
    private UserRole role;
    private boolean clubManager;
    private boolean enabled;
    private boolean mustChangePassword;
    private Instant createdAt;
    private String massarCode;
    private Programme programme;
    private Integer studyYear;
    private Enrolment enrolment;

    public UserResponse() {
    }

    public UserResponse(UUID id, String fullName, String email, UserRole role, boolean enabled, Instant createdAt) {
        this(id, fullName, email, role, false, enabled, createdAt);
    }

    public UserResponse(UUID id, String fullName, String email, UserRole role, boolean clubManager, boolean enabled, Instant createdAt) {
        this(id, fullName, email, role, clubManager, enabled, false, createdAt);
    }

    public UserResponse(
            UUID id,
            String fullName,
            String email,
            UserRole role,
            boolean clubManager,
            boolean enabled,
            boolean mustChangePassword,
            Instant createdAt
    ) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.clubManager = clubManager;
        this.enabled = enabled;
        this.mustChangePassword = mustChangePassword;
        this.createdAt = createdAt;
    }

    public static UserResponse fromEntity(User user) {
        if (user == null) {
            return null;
        }
        UserResponse response = new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isClubManager(),
                user.isEnabled(),
                user.isMustChangePassword(),
                user.getCreatedAt()
        );
        if (user.getRole() == UserRole.STUDENT) {
            response.massarCode = user.getMassarCode();
            response.programme = user.getProgramme();
            response.studyYear = user.getStudyYear();
            response.enrolment = user.getEnrolment();
        }
        return response;
    }

    public String getMassarCode() {
        return massarCode;
    }

    public Programme getProgramme() {
        return programme;
    }

    public Integer getStudyYear() {
        return studyYear;
    }

    /** Null for accounts that are not students. */
    public Enrolment getEnrolment() {
        return enrolment;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public boolean isClubManager() {
        return clubManager;
    }

    public void setClubManager(boolean clubManager) {
        this.clubManager = clubManager;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
