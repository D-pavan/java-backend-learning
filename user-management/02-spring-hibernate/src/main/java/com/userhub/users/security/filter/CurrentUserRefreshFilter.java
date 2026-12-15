package com.userhub.users.security.filter;

import java.io.IOException;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.context.CurrentUser;

/**
 * Reloads the session user on every request: deleted or deactivated users lose their session,
 * role and email changes apply at once. Not a @Component, or it would also run as a plain servlet filter.
 */
public class CurrentUserRefreshFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(CurrentUserRefreshFilter.class);

    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    public CurrentUserRefreshFilter(UserRepository userRepository, SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CurrentUser current) {
            Optional<User> fresh = userRepository.findById(current.getId()).filter(User::isActive);
            if (fresh.isEmpty()) {
                endSession(request, current);
            } else if (changed(current, fresh.get())) {
                replace(request, response, fresh.get());
            }
        }
        chain.doFilter(request, response);
    }

    private static boolean changed(CurrentUser current, User fresh) {
        return current.getRole() != fresh.getRole() || !current.getUsername().equals(fresh.getEmail());
    }

    private static void endSession(HttpServletRequest request, CurrentUser current) {
        log.info("User {} is deleted or deactivated: ending their session", current.getId());
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    private void replace(HttpServletRequest request, HttpServletResponse response, User fresh) {
        CurrentUser updated = CurrentUser.from(fresh);
        updated.eraseCredentials();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(updated, null, updated.getAuthorities()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
