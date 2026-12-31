package org.taskhub.users;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.taskhub.roles.Role;
import org.taskhub.security.TaskHubUserDetailsService;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Aufgabe A13
 *
 * TaskHubUserDetailsService lädt einen Nutzer anhand der E-Mail für Spring Security.
 */
@ExtendWith(MockitoExtension.class)
class TaskHubUserDetailsServiceTest {

    @Mock private UserRepository userRepository;

    @InjectMocks private TaskHubUserDetailsService userDetailsService;

    private Role role(String name) {
        Role r = new Role();
        r.setName(name);
        return r;
    }

    private User user(String email, String passwordHash) {
        User u = new User();
        u.setId(1L);
        u.setFirstName("Alice");
        u.setLastName("Muster");
        u.setEmail(email);
        u.setPassword(passwordHash);
        return u;
    }

    private Set<String> authorityNames(UserDetails details) {
        return details.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }

    @Test
    void loadUserByUsername_ReturnsEmailPasswordHashAndRoles() {
        User alice = user("alice@taskhub.local", "$2a$10$abcdefghijklmnopqrstuv");
        alice.addRole(role("ADMIN"));
        alice.addRole(role("EMPLOYEE"));
        when(userRepository.findByEmail("alice@taskhub.local")).thenReturn(Optional.of(alice));

        UserDetails details = userDetailsService.loadUserByUsername("alice@taskhub.local");

        assertEquals("alice@taskhub.local", details.getUsername());
        // Der gespeicherte Hash wird weitergegeben, Spring vergleicht ihn selbst mit dem PasswordEncoder
        assertEquals("$2a$10$abcdefghijklmnopqrstuv", details.getPassword());
        // Spring Security erwartet Rollen mit dem Präfix "ROLE_"
        assertEquals(Set.of("ROLE_ADMIN", "ROLE_EMPLOYEE"), authorityNames(details));
    }

    @Test
    void loadUserByUsername_UserWithoutRoles_HasNoAuthorities() {
        when(userRepository.findByEmail("bob@taskhub.local"))
                .thenReturn(Optional.of(user("bob@taskhub.local", "$2a$10$hash")));

        UserDetails details = userDetailsService.loadUserByUsername("bob@taskhub.local");

        assertTrue(details.getAuthorities().isEmpty());
    }

    @Test
    void loadUserByUsername_UnknownEmail_ThrowsUsernameNotFound() {
        when(userRepository.findByEmail("niemand@taskhub.local")).thenReturn(Optional.empty());

        // Spring Security erwartet genau diese Exception, keine ResourceNotFoundException
        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("niemand@taskhub.local"));
    }
}
