package org.taskhub.tasks;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.taskhub.exception.ResourceNotFoundException;
import org.taskhub.projects.Project;
import org.taskhub.projects.ProjectRepository;
import org.taskhub.tasks.dto.TaskCreateDto;
import org.taskhub.users.User;
import org.taskhub.users.UserRepository;

import java.util.List;

@RequiredArgsConstructor
@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    
    public Task getTaskById(Long id) {return taskRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Task nicht gefunden mit der ID: " + id)) ;}

    public List<Task> getAllTasks() {return taskRepository.findAll();}

    public List<Task> getTasksByProjectId(Long projectId)
    {
        if (!projectRepository.existsById(projectId))
        {
            throw new ResourceNotFoundException("Projekt exisitert nicht mit der ID: " + projectId);
        }

        return taskRepository.findByProjectId(projectId);
    }

    public Task createTask(TaskCreateDto dto)
    {
        Task createdTask = new Task();

        createdTask.setName(dto.name());
        createdTask.setDescription(dto.description());
        createdTask.setDueDate(dto.dueDate());

        if (dto.projectId() != null)
        {
            createdTask.setProject(findProjectByIdOrThrow(dto.projectId()));
        }

        if (dto.responsibleUserId() != null)
        {
            createdTask.setResponsibleUser(findUserByIdOrThrow(dto.responsibleUserId()));
            createdTask.setProgress(TaskProgress.ASSIGNED);
        }

        return taskRepository.save(createdTask);
    }

    public Task updateTaskProgress(Long taskId, TaskProgress newProgress)
    {
        Task task = findTaskByIdOrThrow(taskId);

        task.setProgress(newProgress);
        return taskRepository.save(task);
    }

    public void deleteTask(Long id)
    {
        if (!taskRepository.existsById(id)) {
            throw new ResourceNotFoundException("Task nicht gefunden mit ID: " + id);
        }
        taskRepository.deleteById(id);
    }

    public Task assignUserToTask(Long taskId, Long userId)
    {

        User responsibleUser = findUserByIdOrThrow(userId);

        Task task = findTaskByIdOrThrow(taskId);

        task.setResponsibleUser(responsibleUser);
        if (task.getProgress() == TaskProgress.UNASSIGNED)
        {
            task.setProgress(TaskProgress.ASSIGNED);
        }
        return taskRepository.save(task);
    }

    public Task removeUserFromTask(Long taskId)
    {
        return taskRepository.findById(taskId).map(task -> {
            task.setResponsibleUser(null);
            if (task.getProgress() == TaskProgress.ASSIGNED)
            {
                task.setProgress(TaskProgress.UNASSIGNED);
            }
            return taskRepository.save(task);
        }).orElseThrow(() -> new ResourceNotFoundException("Task nicht gefunden mit der ID: " + taskId));
    }

    public Task addTaskToProject(Long taskId, Long projectId)
    {
        Project project = findProjectByIdOrThrow(projectId);

        Task task = findTaskByIdOrThrow(taskId);

        task.setProject(project);
        return taskRepository.save(task);
    }

    public Task removeTaskFromProject(Long taskId)
    {
        return taskRepository.findById(taskId).map(task -> {
            task.setProject(null);
            return taskRepository.save(task);
        }).orElseThrow(() -> new ResourceNotFoundException("Task nicht gefunden mit der ID: " + taskId));
    }

    private Project findProjectByIdOrThrow(Long projectId)
    {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projekt nicht gefunden mit der ID: " + projectId));
    }

    private Task findTaskByIdOrThrow(Long taskId)
    {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task nicht gefunden mit der ID: " + taskId));
    }

    private User findUserByIdOrThrow(Long userId)
    {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User nicht gefunden mit der ID: " + userId));
    }


}
