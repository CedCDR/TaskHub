package org.taskhub.roles.dto;

import org.taskhub.roles.Role;

public record RoleDto(
        Long id,

        String name
)
{
    public static RoleDto fromEntity(Role role)
    {
        return new RoleDto(
                role.getId(),
                role.getName()
        );
    }
}
