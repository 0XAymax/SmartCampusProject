package com.demo.smartcampus.user.repository;

import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByMassarCode(String massarCode);

    List<User> findByRole(UserRole role);

    @Query("select user.email from User user")
    List<String> findAllEmails();

    /** Locks in id order so that two imports cannot block each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.role = :role order by user.id")
    List<User> findByRoleForUpdate(@Param("role") UserRole role);

    List<User> findByRoleInAndEnabledTrueAndIdNotOrderByFullNameAscIdAsc(
            Collection<UserRole> roles, UUID id);

    List<User> findByRoleInAndEnabledTrue(Collection<UserRole> roles);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") UUID id);
}
