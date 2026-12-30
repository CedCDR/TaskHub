package org.taskhub.roles.dto;

import jakarta.validation.constraints.NotBlank;

public record RoleCreateDto(
        @NotBlank(message = "Rollenname darf nicht leer sein.")
        String name
) {
}
