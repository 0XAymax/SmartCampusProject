package com.demo.smartcampus.club;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ClubRepository extends JpaRepository<Club, UUID> {
    @EntityGraph(attributePaths = "manager")
    List<Club> findAllByOrderByNameAscIdAsc();
    @EntityGraph(attributePaths = "manager")
    List<Club> findByManagerIdAndActiveTrueOrderByNameAscIdAsc(UUID managerId);
    boolean existsByManagerIdAndActiveTrue(UUID managerId);
    boolean existsByManagerId(UUID managerId);
}
