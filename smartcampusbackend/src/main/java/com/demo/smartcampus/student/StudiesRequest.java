package com.demo.smartcampus.student;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record StudiesRequest(
        @NotNull @Pattern(regexp = MassarCode.PATTERN, message = "must be one letter followed by 9 digits") String massarCode,
        @NotNull Programme programme,
        @NotNull Integer studyYear,
        @NotNull Enrolment enrolment) {
}
