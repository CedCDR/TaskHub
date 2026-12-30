package org.taskhub.tasks;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.taskhub.projects.Project;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Aufgabe A17
 *
 * Neue Tests für deinen bestehenden TaskRepositoryTest. Übernimm die @Nested-Klasse.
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

    private void persistTask(String name, Project project, TaskProgress progress) {
        Task t = new Task();
        t.setName(name);
        t.setProject(project);
        t.setProgress(progress);
        em.persist(t);
    }

    @Nested
    class A17_Zaehlen {

        @Test
        void countByProjectId_CountsOnlyTasksOfThatProject() {
            Project taskhub = persistProject("TaskHub", 1001L);
            Project other = persistProject("Anderes", 1002L);
            persistTask("A", taskhub, TaskProgress.DONE);
            persistTask("B", taskhub, TaskProgress.IN_PROGRESS);
            persistTask("C", taskhub, TaskProgress.UNASSIGNED);
            persistTask("D", other, TaskProgress.DONE);
            em.flush();

            assertEquals(3, taskRepository.countByProjectId(taskhub.getId()));
        }

        @Test
        void countByProjectIdAndProgress_CountsOnlyMatchingStatus() {
            Project taskhub = persistProject("TaskHub", 1003L);
            Project other = persistProject("Anderes", 1004L);
            persistTask("A", taskhub, TaskProgress.DONE);
            persistTask("B", taskhub, TaskProgress.DONE);
            persistTask("C", taskhub, TaskProgress.IN_PROGRESS);
            persistTask("D", other, TaskProgress.DONE);
            em.flush();

            assertEquals(2, taskRepository.countByProjectIdAndProgress(taskhub.getId(), TaskProgress.DONE));
            assertEquals(1, taskRepository.countByProjectIdAndProgress(taskhub.getId(), TaskProgress.IN_PROGRESS));
            assertEquals(0, taskRepository.countByProjectIdAndProgress(taskhub.getId(), TaskProgress.ASSIGNED));
        }
    }
}
