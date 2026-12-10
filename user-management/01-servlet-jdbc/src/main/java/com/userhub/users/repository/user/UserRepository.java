package com.userhub.users.repository.user;

import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    User insert(User user) throws DuplicateEmailException;

    User update(User user) throws DuplicateEmailException, UserNotFoundException;

    Optional<User> findById(long id);

    default User getById(long id) throws UserNotFoundException {
        return findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    Optional<User> findByEmail(String email);

    List<User> findAll();

    boolean existsByEmail(String email);

    void deleteById(long id) throws UserNotFoundException;

    long count();

    long countByRole(Role role);
}
