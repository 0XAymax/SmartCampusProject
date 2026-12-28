package com.demo.smartcampus.classroom.outage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record RoomOutageRequest(@NotNull OffsetDateTime startTime, @NotNull OffsetDateTime endTime,
                                @NotBlank @Size(max = 500) String reason) { }
