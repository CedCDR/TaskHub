package org.taskhub.projects;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.taskhub.exception.ConflictException;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.dto.ProjectCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.List;

@RequiredArgsConstructor
@Service
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public Project getProjectById(Long projectId) {
        return findProjectByIdOrThrow(projectId);
    }

    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    public Project createProject(ProjectCreateDto dto)
    {
        if (projectRepository.existsByProjectNumber(dto.projectNumber()))
        {
            throw new ConflictException("Projektnummer ist bereits vergeben.");
        }

        Project createdProject = new Project();

        createdProject.setName(dto.name());
        createdProject.setProjectNumber(dto.projectNumber());
        createdProject.setProgress(ProjectProgress.ACTIVE);
        createdProject.setIsActive(true);

        // Wenn das dto ein projectLead hat, dann den Nutzer über userRepository finden
        // ProjectLead als Projektleiter und Nutzer des Projekts hinzufügen
        if (dto.projectLeadId() != null)
        {
            User projectLead = findUserByIdOrThrow(dto.projectLeadId());
            createdProject.setProjectLead(projectLead);
            createdProject.addUser(projectLead);
        }

        // Wenn das Set der assignedUserIds nicht leer ist, dann die Nutzer mit den IDs über die  userRepository laden und der Liste assignedUsers übergeben, damit sie dem erstellten Projekt hinzugefügt werden kann
        if (dto.assignedUserIds() != null && !dto.assignedUserIds().isEmpty())
        {
            List<User> assignedUsers = userRepository.findAllById(dto.assignedUserIds());

            // Wenn die Liste nicht alle IDs des DTOs enthält, dann herausfinden welche IDs fehlen und 404 werfen
            if (assignedUsers.size() < dto.assignedUserIds().size())
            {
                List<Long> foundIds = assignedUsers.stream().map(User::getId).toList();
                List<Long> missingIds = dto.assignedUserIds().stream().filter(id -> !foundIds.contains(id)).toList();
                throw new ResourceNotFoundException("User nicht gefunden mit den IDs: " + missingIds);
            }
            assignedUsers.forEach(createdProject::addUser);
        }

        return projectRepository.save(createdProject);
    }

    public void deleteProject(Long projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Projekt nicht gefunden mit der ID: " + projectId);
        }
        projectRepository.deleteById(projectId);
    }

    public Project updateProjectProgress(Long projectId, ProjectProgress newProgress) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projekt nicht gefunden mit der ID: " + projectId));

        project.setProgress(newProgress);
        if (project.getProgress() == ProjectProgress.ACTIVE) {
            project.setIsActive(true);
        } else {
            project.setIsActive(false);
        }
        return projectRepository.save(project);
    }

    public Project addUserToProject(Long projectId, Long userId)
    {
        Project project = findProjectByIdOrThrow(projectId);
        User user = findUserByIdOrThrow(userId);
        project.addUser(user);
        return projectRepository.save(project);
    }

    public Project removeUserFromProject(Long projectId, Long userId)
    {
        Project project = findProjectByIdOrThrow(projectId);
        User user = findUserByIdOrThrow(userId);
        if (!project.getAssignedUsers().contains(user))
        {
            throw new ResourceNotFoundException("Der Nutzer mit der ID: " + userId + " befindet sich nicht in diesem Projekt.");
        }
        project.removeUser(user);
        return projectRepository.save(project);
    }

    public Project assignLeadToProject(Long projectId, Long userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projekt nicht gefunden mit ID: " + projectId));

        User projectLead = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit ID: " + userId));

        project.setProjectLead(projectLead);
        project.addUser(projectLead);
        return projectRepository.save(project);
    }

    public Project removeLeadFromProject(Long projectId) {
        return projectRepository.findById(projectId).map(project -> {
            project.setProjectLead(null);
            return projectRepository.save(project);
        }).orElseThrow(() -> new ResourceNotFoundException("Projekt nicht gefunden mit der ID: " + projectId));
    }

    private Project findProjectByIdOrThrow(Long projectId)
    {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projekt nicht gefunden mit der ID: " + projectId));
    }
    private User findUserByIdOrThrow(Long userId)
    {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit der ID: " + userId));
    }
}

