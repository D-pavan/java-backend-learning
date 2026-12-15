package com.userhub.users.model.user;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import com.userhub.users.model.avatar.Avatar;

/** Bean Validation runs again before every INSERT/UPDATE as a last check. */
@Entity
@Table(name = "users")
public class User {

    // Shared with request validation.
    public static final int NAME_MAX_LENGTH = 100;
    public static final int EMAIL_MAX_LENGTH = 254;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "name is required")
    @Size(max = NAME_MAX_LENGTH, message = "name must be at most {max} characters")
    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String name;

    @NotBlank(message = "email is required")
    @Size(max = EMAIL_MAX_LENGTH, message = "email must be at most {max} characters")
    @Email(message = "email must look like name@example.com")
    @Column(nullable = false, length = EMAIL_MAX_LENGTH, unique = true)
    private String email;

    @NotBlank(message = "password hash is required")
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @NotNull(message = "role is required")
    @Enumerated(EnumType.STRING)
    // VARCHAR column, not a MySQL ENUM.
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // orphanRemoval deletes the old avatar row when the picture is replaced or removed.
    @OneToOne(fetch = FetchType.LAZY, orphanRemoval = true)
    @JoinColumn(name = "avatar_id")
    private Avatar avatar;

    // Optimistic locking: a concurrent update fails instead of overwriting.
    @Version
    @Column(nullable = false)
    private long version;

    // For JPA.
    protected User() {
    }

    public User(String name, String email, String passwordHash, Role role) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = Objects.requireNonNull(role, "role");
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Avatar getAvatar() {
        return avatar;
    }

    public boolean hasAvatar() {
        return avatar != null;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public void updateProfile(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void changeRole(Role role) {
        this.role = Objects.requireNonNull(role, "role");
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setAvatar(Avatar avatar) {
        this.avatar = avatar;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof User other && id != null && id.equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return User.class.hashCode();
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", email=" + email + ", role=" + role + ", active=" + active + '}';
    }
}
