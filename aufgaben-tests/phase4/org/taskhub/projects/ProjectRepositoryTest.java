package org.taskhub.projects;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.taskhub.tenants.Tenant;
import org.taskhub.users.User;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Aufgaben A16 und A18
 *
 * Echter Datenbank-Test (H2) für neue Abfragen im ProjectRepository.
 */
@DataJpaTest
class ProjectRepositoryTest {

    @Autowired private TestEntityManager em;
    @Autowired private ProjectRepository projectRepository;

    private User persistUser(String firstName, String email) {
        User u = new User();
        u.setFirstName(firstName);
        u.setLastName("Muster");
        u.setEmail(email);
        return em.persist(u);
    }

    private Project newProject(String name, long number) {
        Project p = new Project();
        p.setName(name);
        p.setProjectNumber(number);
        return p;
    }

    private Tenant persistTenant(String name) {
        Tenant t = new Tenant();
        t.setName(name);
        return em.persist(t);
    }

    private List<String> names(List<Project> projects) {
        return projects.stream().map(Project::getName).sorted().toList();
    }

    @Nested
    class A16_ProjekteEinesNutzers {

        @Test
        void findByAssignedUsersId_ReturnsOnlyProjectsWhereUserIsMember() {
            User alice = persistUser("Alice", "alice@taskhub.local");
            User bob = persistUser("Bob", "bob@taskhub.local");

            Project p1 = newProject("Nur Alice", 1001L);
            p1.addUser(alice);
            Project p2 = newProject("Alice und Bob", 1002L);
            p2.addUser(alice);
            p2.addUser(bob);
            Project p3 = newProject("Nur Bob", 1003L);
            p3.addUser(bob);
            em.persist(p1);
            em.persist(p2);
            em.persist(p3);
            em.flush();

            List<Project> result = projectRepository.findByAssignedUsersId(alice.getId());

            assertEquals(List.of("Alice und Bob", "Nur Alice"), names(result));
        }

        @Test
        void findByAssignedUsersId_ReturnsEmptyList_ForUserWithoutProjects() {
            User carol = persistUser("Carol", "carol@taskhub.local");
            em.persist(newProject("Fremd", 1004L));
            em.flush();

            assertTrue(projectRepository.findByAssignedUsersId(carol.getId()).isEmpty());
        }
    }

    @Nested
    class A18_Mandanten {

        @Test
        void findByTenantId_ReturnsOnlyProjectsOfThatTenant() {
            Tenant kundeA = persistTenant("Kunde A");
            Tenant kundeB = persistTenant("Kunde B");

            Project a1 = newProject("A1", 2001L);
            a1.setTenant(kundeA);
            Project a2 = newProject("A2", 2002L);
            a2.setTenant(kundeA);
            Project b1 = newProject("B1", 2003L);
            b1.setTenant(kundeB);
            em.persist(a1);
            em.persist(a2);
            em.persist(b1);
            em.flush();

            assertEquals(List.of("A1", "A2"), names(projectRepository.findByTenantId(kundeA.getId())));
            assertEquals(List.of("B1"), names(projectRepository.findByTenantId(kundeB.getId())));
        }

        @Test
        void userAndProject_KeepTheirTenantAfterReload() {
            Tenant kunde = persistTenant("Kunde C");
            User alice = persistUser("Alice", "alice-c@taskhub.local");
            alice.setTenant(kunde);
            Project p = newProject("C1", 3001L);
            p.setTenant(kunde);
            em.persist(p);
            em.flush();
            em.clear(); // Cache leeren, damit wirklich aus der DB gelesen wird

            assertEquals("Kunde C", em.find(User.class, alice.getId()).getTenant().getName());
            assertEquals("Kunde C", em.find(Project.class, p.getId()).getTenant().getName());
        }
    }
}
