package org.taskhub.tasks.dto;

import jakarta.validation.constraints.NotNull;
import org.taskhub.tasks.TaskProgress;

public record TaskProgressUpdateDto(
        @NotNull(message = "Der Fortschritt muss angegeben sein.")
        TaskProgress progress

) {
}
