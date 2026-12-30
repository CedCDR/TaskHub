package org.taskhub.projects;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.taskhub.users.User;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Aufgabe A16
 *
 * Project.hasMember(Long userId) – reiner Java-Test ohne Spring und ohne Mocks.
 * Vergleiche über die ID: User hat kein equals(), zwei Objekte mit derselben ID wären sonst verschieden.
 */
class ProjectTest {

    private User user(Long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    @Nested
    class A16_HasMember {

        @Test
        void hasMember_ReturnsTrue_ForAssignedUser() {
            Project p = new Project();
            p.addUser(user(2L));
            p.addUser(user(3L));

            assertTrue(p.hasMember(3L));
        }

        @Test
        void hasMember_ReturnsFalse_ForOtherUser() {
            Project p = new Project();
            p.addUser(user(2L));

            assertFalse(p.hasMember(99L));
        }

        @Test
        void hasMember_ReturnsFalse_WhenProjectHasNoMembers() {
            assertFalse(new Project().hasMember(2L));
        }
    }
}
