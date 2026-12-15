package com.userhub.users.security.context;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

/** Session principal. The password hash is erased after login. */
public final class CurrentUser implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final long id;
    private final String email;
    private final Role role;
    private final boolean active;
    private String passwordHash;

    private CurrentUser(long id, String email, Role role, boolean active, String passwordHash) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.active = active;
        this.passwordHash = passwordHash;
    }

    public static CurrentUser from(User user) {
        return new CurrentUser(user.getId(), user.getEmail(), user.getRole(), user.isActive(), user.getPasswordHash());
    }

    public long getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isSelf(long userId) {
        return id == userId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CurrentUser other && id == other.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    @Override
    public String toString() {
        return "CurrentUser{id=" + id + ", email=" + email + ", role=" + role + '}';
    }
}
