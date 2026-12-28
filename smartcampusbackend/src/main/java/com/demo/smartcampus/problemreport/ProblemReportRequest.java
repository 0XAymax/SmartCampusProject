package com.demo.smartcampus.problemreport;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ProblemReportRequest(@NotNull UUID classroomId, @NotNull ProblemCategory category,
        @NotBlank @Size(max = 2000) String description) { }
