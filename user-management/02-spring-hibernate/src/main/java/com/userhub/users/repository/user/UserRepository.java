package com.userhub.users.repository.user;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // SELECT ... FOR UPDATE, ordered by id so concurrent callers lock in the same order.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<User> findByRoleAndActiveTrueOrderByIdAsc(Role role);

    // Fetches avatars in the same query (no N+1).
    @Query("""
            select u from User u left join fetch u.avatar
            where (:role is null or u.role = :role)
              and (:active is null or u.active = :active)
            order by u.id""")
    List<User> search(@Param("role") Role role, @Param("active") Boolean active);
}
