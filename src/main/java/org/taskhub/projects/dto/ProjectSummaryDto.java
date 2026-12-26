package org.taskhub.projects.dto;

import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectProgress;
import org.taskhub.users.User;
import org.taskhub.users.dto.UserSummaryDto;

public record ProjectSummaryDto(
        Long id,

        String name,

        Long projectNumber,

        ProjectProgress progress,

        UserSummaryDto projectLead
)
{
    public static ProjectSummaryDto fromEntity(Project project)
    {
        UserSummaryDto projectLeadDto = null;
        if (project.getProjectLead() != null)
        {
            User projectLead = project.getProjectLead();
            projectLeadDto = UserSummaryDto.fromEntity(projectLead);
        }

        return new ProjectSummaryDto(
                project.getId(),
                project.getName(),
                project.getProjectNumber(),
                project.getProgress(),
                projectLeadDto
        );
    }
}
