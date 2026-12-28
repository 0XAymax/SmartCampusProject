package com.demo.smartcampus.club;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ClubRequest(@NotBlank @Size(max = 100) String name, UUID managerId, @NotNull Boolean active) { }
