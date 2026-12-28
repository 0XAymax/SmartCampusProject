package com.demo.smartcampus.problemreport;

import jakarta.validation.constraints.NotNull;

public record ProblemStatusRequest(@NotNull ProblemStatus status) { }
