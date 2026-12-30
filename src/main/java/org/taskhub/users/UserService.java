package org.taskhub.users;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.roles.Role;
import org.taskhub.roles.RoleRepository;
import org.taskhub.users.dto.UserCreateDto;

import java.util.List;

//RequiredArgsConstructor erstellt einen Konstruktor für alle final Attribute
@RequiredArgsConstructor

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public User getUserById(Long id){
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit der ID: " + id));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User createUser(UserCreateDto dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new ConflictException("E-Mail ist bereits vergeben!");
        }

        User createdUser = new User();

        createdUser.setFirstName(dto.firstName());
        createdUser.setLastName(dto.lastName());
        createdUser.setEmail(dto.email());

        String hashedPassword = passwordEncoder.encode(dto.password());
        createdUser.setPassword(hashedPassword);

        return userRepository.save(createdUser);
    }

    public void deleteUser(Long id)
    {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User nicht gefunden  mit ID: " + id);
        }
        userRepository.deleteById(id);
    }

    @Transactional
    public User assignRoleToUser(Long userId, Long roleId)
    {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit der ID: " + userId));

        Role rolle = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Rolle nicht gefunden mit der ID: " + roleId));

        user.addRole(rolle);
        return userRepository.save(user);
    }

    @Transactional
    public User removeRoleFromUser(Long userId, Long roleId)
    {
        return userRepository.findById(userId).map(user  -> {
            //Alle Rollen des Nutzers werden gelistet und die Rolle dessen ID im Parameter gleicht, wird entfernt
            user.getRoles().removeIf(r -> r.getId().equals(roleId));
            return userRepository.save(user);
        }).orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit der ID: " + userId));
    }
}
