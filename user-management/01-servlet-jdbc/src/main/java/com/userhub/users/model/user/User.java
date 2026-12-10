package com.userhub.users.model.user;

import java.time.Instant;
import java.util.Objects;

public final class User {

    private final Long id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final AvatarInfo avatar;

    private User(Builder b) {
        this.id = b.id;
        this.name = requireText(b.name, "name");
        this.email = requireText(b.email, "email");
        this.passwordHash = requireText(b.passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(b.role, "role is required");
        this.active = b.active;
        this.createdAt = b.createdAt;
        this.updatedAt = b.updatedAt;
        this.avatar = b.avatar;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id).name(name).email(email).passwordHash(passwordHash)
                .role(role).active(active).createdAt(createdAt).updatedAt(updatedAt).avatar(avatar);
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

    public AvatarInfo getAvatar() {
        return avatar;
    }

    public boolean hasAvatar() {
        return avatar != null;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof User other && id != null && id.equals(other.id));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", email=" + email + ", role=" + role + ", active=" + active + '}';
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    public static final class Builder {

        private Long id;
        private String name;
        private String email;
        private String passwordHash;
        private Role role;
        private boolean active = true;
        private Instant createdAt;
        private Instant updatedAt;
        private AvatarInfo avatar;

        private Builder() {
        }

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder passwordHash(String passwordHash) {
            this.passwordHash = passwordHash;
            return this;
        }

        public Builder role(Role role) {
            this.role = role;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder avatar(AvatarInfo avatar) {
            this.avatar = avatar;
            return this;
        }

        public User build() {
            return new User(this);
        }
    }
}
