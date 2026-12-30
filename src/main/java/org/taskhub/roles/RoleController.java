package org.taskhub.roles;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.taskhub.roles.dto.RoleCreateDto;
import org.taskhub.roles.dto.RoleDto;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleDto> getRoleById(@PathVariable Long id)
    {
        Role role = roleService.getRoleById(id);
        RoleDto response = RoleDto.fromEntity(role);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<RoleDto>> getAllRoles()
    {
        List<Role> roles = roleService.getAllRoles();

        List<RoleDto> response = roles.stream().map(RoleDto::fromEntity).toList();

        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<RoleDto> createRole(@Valid @RequestBody RoleCreateDto dto)
    {
        Role createdRole = roleService.createRole(dto);

        URI location = URI.create("/api/v1/roles/" + createdRole.getId());

        RoleDto response = RoleDto.fromEntity(createdRole);

        return ResponseEntity.created(location).body(response);
    }
}
