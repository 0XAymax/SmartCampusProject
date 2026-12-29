package com.demo.smartcampus.user.dto;

import com.demo.smartcampus.student.MassarCode;
import com.demo.smartcampus.student.Programme;
import com.demo.smartcampus.user.entity.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateUserRequest {

    @NotBlank
    @Size(max = 100)
    private String fullName;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotBlank
    @Size(min = 8, max = 72)
    private String temporaryPassword;

    @NotNull
    private UserRole role;

    private boolean clubManager;

    @Pattern(regexp = MassarCode.PATTERN, message = "must be one letter followed by 9 digits")
    private String massarCode;

    private Programme programme;

    private Integer studyYear;

    public String getMassarCode() {
        return massarCode;
    }

    public void setMassarCode(String massarCode) {
        this.massarCode = massarCode;
    }

    public Programme getProgramme() {
        return programme;
    }

    public void setProgramme(Programme programme) {
        this.programme = programme;
    }

    public Integer getStudyYear() {
        return studyYear;
    }

    public void setStudyYear(Integer studyYear) {
        this.studyYear = studyYear;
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

    public String getTemporaryPassword() {
        return temporaryPassword;
    }

    public void setTemporaryPassword(String temporaryPassword) {
        this.temporaryPassword = temporaryPassword;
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
}
