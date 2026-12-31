package org.taskhub.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.taskhub.roles.Role;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

@Service
public class TaskHubUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public TaskHubUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Nutzer existiert nicht mit der E-Mail: " + username));
        // Spring braucht die Rollen als Text, nicht als Role-Entities. .roles(...) erwartet ein Array
        // und setzt "ROLE_" selbst davor (aus "ADMIN" wird "ROLE_ADMIN" für hasRole('ADMIN'))
        String[] userRoles = user.getRoles().stream().map(Role::getName)
                .toArray(String[]::new);

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(userRoles)
                .build();
    }
}
