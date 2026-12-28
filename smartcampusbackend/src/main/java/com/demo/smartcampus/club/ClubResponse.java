package com.demo.smartcampus.club;

import java.time.Instant;
import java.util.UUID;

public record ClubResponse(UUID id, String name, UUID managerId, String managerName, boolean active,
                           Instant createdAt, Instant updatedAt) {
    public static ClubResponse from(Club club) {
        return new ClubResponse(club.getId(), club.getName(),
                club.getManager() == null ? null : club.getManager().getId(),
                club.getManager() == null ? null : club.getManager().getFullName(),
                club.isActive(), club.getCreatedAt(), club.getUpdatedAt());
    }
}
