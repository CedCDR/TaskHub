package org.taskhub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskhub.exception.ConflictException;
import org.taskhub.roles.Role;
import org.taskhub.roles.RoleRepository;
import org.taskhub.roles.RoleService;
import org.taskhub.roles.dto.RoleCreateDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Aufgabe A11
 *
 * RoleService mit getAllRoles() und createRole(RoleCreateDto).
 */
@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock private RoleRepository roleRepository;

    @InjectMocks private RoleService roleService;

    @Test
    void getAllRoles_ReturnsAllFromRepository() {
        Role admin = new Role();
        admin.setName("ADMIN");
        when(roleRepository.findAll()).thenReturn(List.of(admin));

        assertEquals(1, roleService.getAllRoles().size());
    }

    @Test
    void createRole_SavesRoleWithName() {
        when(roleRepository.existsByName("ADMIN")).thenReturn(false);
        when(roleRepository.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));

        Role result = roleService.createRole(new RoleCreateDto("ADMIN"));

        assertEquals("ADMIN", result.getName());
        verify(roleRepository).save(any(Role.class));
    }

    @Test
    void createRole_NormalizesNameToTrimmedUppercase() {
        // " admin " und "ADMIN" sollen dieselbe Rolle sein
        when(roleRepository.existsByName("ADMIN")).thenReturn(false);
        when(roleRepository.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));

        roleService.createRole(new RoleCreateDto("  admin "));

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository).save(captor.capture());
        assertEquals("ADMIN", captor.getValue().getName());
    }

    @Test
    void createRole_ThrowsConflict_WhenNameExists() {
        when(roleRepository.existsByName("ADMIN")).thenReturn(true);

        assertThrows(ConflictException.class, () -> roleService.createRole(new RoleCreateDto("admin")));
        verify(roleRepository, never()).save(any());
    }
}
