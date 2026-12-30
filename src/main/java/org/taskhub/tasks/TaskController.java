package org.taskhub.tasks;


import jakarta.validation.Valid;
import org.apache.coyote.BadRequestException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.taskhub.tasks.dto.*;
import org.taskhub.users.User;
import org.taskhub.users.dto.UserSummaryDto;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskDetailDto> getTaskById(@PathVariable Long id) {
        Task task = taskService.getTaskById(id);
        return ResponseEntity.ok(TaskDetailDto.fromEntity(task));
    }

    @GetMapping()
    public ResponseEntity<List<TaskSummaryDto>> getAllTasks(@RequestParam(required = false) Long projectId) {

        if (projectId == null)
        {
            List<Task> tasks = taskService.getAllTasks();

            List<TaskSummaryDto> response = tasks.stream()
                    .map(TaskSummaryDto::fromEntity).toList();

            return ResponseEntity.ok(response);
        }
        List<Task> projectTasks = taskService.getTasksByProjectId(projectId);
        List<TaskSummaryDto> response = projectTasks.stream()
                .map(TaskSummaryDto::fromEntity).toList();
        return ResponseEntity.ok(response);
    }

    @PostMapping()
    public ResponseEntity<TaskDetailDto> createTask(@Valid @RequestBody TaskCreateDto dto) {
        Task createdTask = taskService.createTask(dto);

        URI location = URI.create("/api/v1/tasks/" + createdTask.getId());

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(createdTask);

        return ResponseEntity.created(location).body(responseDto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<TaskDetailDto> updateTaskProgress(@PathVariable Long id, @Valid @RequestBody TaskProgressUpdateDto dto) {

        Task updatedTask = taskService.updateTaskProgress(id, dto.progress());

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(updatedTask);

        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/{taskId}/assignee/{userId}")
    public ResponseEntity<TaskDetailDto> assignUserToTask(@PathVariable Long taskId, @PathVariable Long userId) {
        Task assignedTask = taskService.assignUserToTask(taskId, userId);

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(assignedTask);

        return ResponseEntity.ok(responseDto);
    }

    @DeleteMapping("/{taskId}/assignee")
    public ResponseEntity<TaskDetailDto> removeUserFromTask(@PathVariable Long taskId) {
        Task task = taskService.removeUserFromTask(taskId);

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(task);

        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/{taskId}/project/{projectId}")
    public ResponseEntity<TaskDetailDto> addTaskToProject(@PathVariable Long taskId, @PathVariable Long projectId) {
        Task addedTaks = taskService.addTaskToProject(taskId, projectId);

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(addedTaks);

        return ResponseEntity.ok(responseDto);
    }

    @DeleteMapping("/{taskId}/project")
    public ResponseEntity<TaskDetailDto> removeTaskFromProject(@PathVariable Long taskId) {
        Task task = taskService.removeTaskFromProject(taskId);

        TaskDetailDto responseDto = TaskDetailDto.fromEntity(task);

        return ResponseEntity.ok(responseDto);
    }
}
