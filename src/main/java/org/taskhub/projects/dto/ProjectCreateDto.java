package org.taskhub.projects.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record ProjectCreateDto(
        @NotBlank(message = "Projektname darf nicht leer sein.")
        String name,

        @NotNull(message = "Projektnummer darf nicht null sein.")
        Long projectNumber,

        Long projectLeadId,

        Set<Long> assignedUserIds
) {
}
