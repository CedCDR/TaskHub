package org.taskhub.tasks.dto;


import jakarta.validation.constraints.NotBlank;


import java.util.Date;

public record TaskCreateDto(
        @NotBlank(message = "Die Aufgabe muss einen Namen haben")
        String name,

        String description,

        Date dueDate


) {
}
