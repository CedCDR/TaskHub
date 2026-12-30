package org.taskhub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.taskhub.roles.Role;
import org.taskhub.roles.RoleRepository;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;
import org.taskhub.users.UserService;
import org.taskhub.users.dto.UserCreateDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Legt beim Start die Standardrollen und einen Admin-Account an, falls sie noch fehlen.
// Kann bei jedem Start laufen, ohne etwas doppelt anzulegen.
@Component
public class DataInitializer implements CommandLineRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    // Zugangsdaten des Start-Admins aus application.properties (taskhub.admin.*).
    // Stehen bewusst nicht im Code: Das Passwort kann auf dem Server per Umgebungsvariable gesetzt werden.
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           UserService userService,
                           @Value("${taskhub.admin.email}") String adminEmail,
                           @Value("${taskhub.admin.password}") String adminPassword) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) throws Exception {
        // Ohne Rollen könnte niemand Rechte vergeben
        // Rollen zuweisen darf nur ADMIN, daher werden sie beim Start angelegt
        for (String roleName : List.of("ADMIN", "PROJECT_LEAD", "EMPLOYEE")) {
            if (!roleRepository.existsByName(roleName)) {
                Role role = new Role();
                role.setName(roleName);
                roleRepository.save(role);
            }
        }

        // Legt einen Admin Nutzer mit E-Mail und Passwort aus application.properties an
        if (!userRepository.existsByEmail(adminEmail)) {
            UserCreateDto userDto = new UserCreateDto("Admin", "Admin", adminEmail, adminPassword);
            User adminUser = userService.createUser(userDto);
            // IllegalStateException weil die Rolle nur fehlen kann, wenn die Schleife oben fehlerhaft ist. Programmierfehler, kein 404
            Role adminRole = roleRepository.findByName("ADMIN").
                    orElseThrow(() -> new IllegalStateException("Rolle ADMIN existiert nicht."));
            userService.assignRoleToUser(adminUser.getId(), adminRole.getId());
        }
    }
}
