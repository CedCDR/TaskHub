package org.taskhub.projects.dto;

import jakarta.validation.constraints.NotNull;
import org.taskhub.projects.ProjectProgress;

public record ProjectProgressUpdateDto(
        @NotNull(message  = "Fortschritt des Projekts darf nicht null sein.")
        ProjectProgress progress
) {
}
