package org.taskhub.roles;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.roles.dto.RoleCreateDto;
import org.taskhub.roles.dto.RoleDto;

import java.util.List;

@RequiredArgsConstructor

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public Role getRoleById(Long id) {
        return roleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Rolle nicht gefunden mit der ID: " + id));
    }

    public List<Role> getAllRoles() {return roleRepository.findAll();}

    public Role createRole(RoleCreateDto dto)
    {
        // Rollennamen werden komplett groß geschrieben ohne Whitespaces
        String createdRoleName = dto.name().trim().toUpperCase();
        if (roleRepository.existsByName(createdRoleName))
        {
            throw new ConflictException("Rolle mit diesem Namen existiert bereits.");
        }
        Role createdRole = new Role();
        createdRole.setName(createdRoleName);
        return roleRepository.save(createdRole);
    }
}
