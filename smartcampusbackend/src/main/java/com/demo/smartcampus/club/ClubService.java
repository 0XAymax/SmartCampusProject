package com.demo.smartcampus.club;

import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClubService {
    private final ClubRepository clubs;
    private final UserRepository users;
    private final EntityManager entityManager;

    public ClubService(ClubRepository clubs, UserRepository users, EntityManager entityManager) {
        this.clubs = clubs;
        this.users = users;
        this.entityManager = entityManager;
    }

    public List<ClubResponse> all() {
        return clubs.findAllByOrderByNameAscIdAsc().stream().map(ClubResponse::from).toList();
    }

    public List<ClubResponse> mine(String email) {
        User user = users.findByEmail(email).orElseThrow(() -> new AccessDeniedException("User not found"));
        return clubs.findByManagerIdAndActiveTrueOrderByNameAscIdAsc(user.getId())
                .stream().map(ClubResponse::from).toList();
    }

    @Transactional
    public ClubResponse create(ClubRequest request) {
        User manager = lockManager(request.managerId());
        Club club = clubs.saveAndFlush(new Club(request.name().trim(), manager, request.active()));
        refreshFlag(manager);
        return ClubResponse.from(club);
    }

    @Transactional
    public ClubResponse update(UUID id, ClubRequest request) {
        Club club = clubs.findById(id).orElseThrow(() -> new ClubNotFoundException(id));
        UUID oldManagerId = club.getManager() == null ? null : club.getManager().getId();
        TreeSet<UUID> ids = new TreeSet<>();
        if (oldManagerId != null) ids.add(oldManagerId);
        if (request.managerId() != null) ids.add(request.managerId());
        java.util.Map<UUID, User> locked = new java.util.HashMap<>();
        for (UUID managerId : ids) {
            locked.put(managerId, users.findByIdForUpdate(managerId)
                    .orElseThrow(() -> new IllegalArgumentException("Manager not found")));
        }
        entityManager.refresh(club, LockModeType.PESSIMISTIC_WRITE);
        UUID currentManagerId = club.getManager() == null ? null : club.getManager().getId();
        if (!Objects.equals(oldManagerId, currentManagerId)) {
            throw new ReservationConflictException("The club changed; refresh and try again");
        }
        User manager = request.managerId() == null ? null : locked.get(request.managerId());
        // Existing disabled managers may remain assigned, but cannot be newly assigned.
        if (manager != null && (manager.getRole() != UserRole.STUDENT
                || (!manager.isEnabled() && !Objects.equals(oldManagerId, manager.getId())))) {
            throw new IllegalArgumentException("Manager must be an enabled student");
        }
        club.setName(request.name().trim());
        club.setManager(manager);
        club.setActive(request.active());
        clubs.saveAndFlush(club);
        locked.values().forEach(this::refreshFlag);
        return ClubResponse.from(club);
    }

    private User lockManager(UUID id) {
        if (id == null) return null;
        User user = users.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Manager not found"));
        if (user.getRole() != UserRole.STUDENT || !user.isEnabled()) {
            throw new IllegalArgumentException("Manager must be an enabled student");
        }
        return user;
    }

    private void refreshFlag(User user) {
        if (user != null) user.setClubManager(clubs.existsByManagerIdAndActiveTrue(user.getId()));
    }
}
