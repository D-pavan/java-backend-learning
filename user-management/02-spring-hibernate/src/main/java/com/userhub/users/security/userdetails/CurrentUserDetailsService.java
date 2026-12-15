package com.userhub.users.security.userdetails;

import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userhub.users.aop.logging.LogEvent;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.context.CurrentUser;

/** Loads users by email for login and stores upgraded password hashes. */
@Service
public class CurrentUserDetailsService implements UserDetailsService, UserDetailsPasswordService {

    private final UserRepository userRepository;

    public CurrentUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .map(CurrentUser::from)
                .orElseThrow(() -> new UsernameNotFoundException("No user with that email"));
    }

    @Override
    @Transactional
    @LogEvent("Upgraded password hash of user #{#result.id}")
    public UserDetails updatePassword(UserDetails user, String newPasswordHash) {
        User stored = userRepository.findByEmail(user.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("No user with that email"));
        stored.changePasswordHash(newPasswordHash);
        return CurrentUser.from(stored);
    }
}
