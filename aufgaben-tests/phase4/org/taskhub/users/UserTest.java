package org.taskhub.users;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.taskhub.roles.Role;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Aufgabe A16
 *
 * User.hasRole(String roleName) – reiner Java-Test ohne Spring und ohne Mocks.
 */
class UserTest {

    private Role role(String name) {
        Role r = new Role();
        r.setName(name);
        return r;
    }

    @Nested
    class A16_HasRole {

        @Test
        void hasRole_ReturnsTrue_WhenUserHasRole() {
            User u = new User();
            u.addRole(role("EMPLOYEE"));
            u.addRole(role("ADMIN"));

            assertTrue(u.hasRole("ADMIN"));
        }

        @Test
        void hasRole_ReturnsFalse_WhenUserHasOtherRoles() {
            User u = new User();
            u.addRole(role("EMPLOYEE"));

            assertFalse(u.hasRole("ADMIN"));
        }

        @Test
        void hasRole_ReturnsFalse_WhenUserHasNoRoles() {
            assertFalse(new User().hasRole("ADMIN"));
        }
    }
}
