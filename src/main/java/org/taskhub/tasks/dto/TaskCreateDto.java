package org.taskhub.tasks.dto;


import jakarta.validation.constraints.NotBlank;
import org.taskhub.tasks.Task;
import org.taskhub.users.User;
import org.taskhub.users.dto.UserSummaryDto;

import java.util.Date;

public record TaskCreateDto(
        @NotBlank(message = "Die Aufgabe muss einen Namen haben")
        String name,

        String description,

        Date dueDate,

        Long projectId,

        Long responsibleUserId
)
{}
