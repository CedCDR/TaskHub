package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.taskhub.projects.Project;
import org.taskhub.tasks.Task;
import org.taskhub.tasks.TaskRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Aufgabe A10
 *
 * Echter Datenbank-Test (H2 im Speicher) für die neue Repository-Methode findByProjectId.
 * Hier wird nichts gemockt: Spring Data muss die Methode aus ihrem Namen ableiten können.
 */
@DataJpaTest
class TaskRepositoryTest {

    @Autowired private TestEntityManager em;
    @Autowired private TaskRepository taskRepository;

    private Project persistProject(String name, long number) {
        Project p = new Project();
        p.setName(name);
        p.setProjectNumber(number);
        return em.persist(p);
    }

    private Task persistTask(String name, Project project) {
        Task t = new Task();
        t.setName(name);
        t.setProject(project);
        return em.persist(t);
    }

    @Test
    void findByProjectId_ReturnsOnlyTasksOfThatProject() {
        Project taskhub = persistProject("TaskHub", 1001L);
        Project other = persistProject("Anderes", 1002L);
        persistTask("A", taskhub);
        persistTask("B", taskhub);
        persistTask("C", other);
        persistTask("Ohne Projekt", null);
        em.flush();

        List<Task> result = taskRepository.findByProjectId(taskhub.getId());

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(t -> t.getProject().getId().equals(taskhub.getId())));
    }

    @Test
    void findByProjectId_ReturnsEmptyList_WhenProjectHasNoTasks() {
        Project empty = persistProject("Leer", 1003L);
        em.flush();

        assertTrue(taskRepository.findByProjectId(empty.getId()).isEmpty());
    }
}
