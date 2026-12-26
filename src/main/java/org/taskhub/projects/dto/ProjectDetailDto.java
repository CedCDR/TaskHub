package org.taskhub.projects.dto;

import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectProgress;
import org.taskhub.users.User;
import org.taskhub.users.dto.UserDetailDto;
import org.taskhub.users.dto.UserSummaryDto;

import java.util.ArrayList;
import java.util.List;

public record ProjectDetailDto(
        Long id,

        String name,

        Long projectNumber,

        Boolean isActive,

        ProjectProgress progress,

        UserSummaryDto projectLead,

        List<UserSummaryDto> assignedUsers
)
{
    public static ProjectDetailDto fromEntity(Project project)
    {
        UserSummaryDto projectLeadDto = null;
        List<UserSummaryDto> assignedUsers = new ArrayList<>();
        if (project.getProjectLead() != null)
        {
            User projectLead = project.getProjectLead();
            projectLeadDto = UserSummaryDto.fromEntity(projectLead);
        }

        if (!project.getAssignedUsers().isEmpty())
        {
            for (User assignedUser : project.getAssignedUsers()) {
                UserSummaryDto assignedUserDto = UserSummaryDto.fromEntity(assignedUser);
                assignedUsers.add(assignedUserDto);
        }

        }

        return new ProjectDetailDto(
                project.getId(),
                project.getName(),
                project.getProjectNumber(),
                project.getIsActive(),
                project.getProgress(),
                projectLeadDto,
                assignedUsers
        );
    }
}
