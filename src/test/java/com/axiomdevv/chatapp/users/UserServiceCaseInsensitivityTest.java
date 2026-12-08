package com.axiomdevv.chatapp.users;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The case policy: usernames keep their case but are unique ignoring case;
 * emails are stored lowercase. Checked at two levels:
 * the service (friendly exceptions) and the database (migration V2, the real guarantee).
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(UserService.class)
class UserServiceCaseInsensitivityTest {

    private static final String HASH = "hashed-password";

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    // ---------- usernames: service ----------

    @Test
    void usernameKeepsTheCaseItWasRegisteredWith() {
        User user = userService.createUser("Naystar", "naystar@example.com", HASH);

        assertEquals("Naystar", user.getUsername());
    }

    @Test
    void usernameDifferingOnlyByCaseIsTaken() {
        userService.createUser("Naystar", "naystar@example.com", HASH);

        assertThrows(UsernameTakenException.class,
                () -> userService.createUser("naystar", "other@example.com", HASH));
    }

    @Test
    void findByUsernameIgnoresCase() {
        userService.createUser("Naystar", "naystar@example.com", HASH);

        User found = userService.findByUsername("NAYSTAR").orElseThrow();

        assertEquals("Naystar", found.getUsername());
    }

    // ---------- emails: service ----------

    @Test
    void emailIsStoredLowercase() {
        User user = userService.createUser("Naystar", "Naystar@Example.COM", HASH);

        assertEquals("naystar@example.com", user.getEmail());
    }

    @Test
    void emailDifferingOnlyByCaseIsTaken() {
        userService.createUser("Naystar", "naystar@example.com", HASH);

        assertThrows(EmailTakenException.class,
                () -> userService.createUser("john", "NAYSTAR@example.com", HASH));
    }

    @Test
    void findByEmailIgnoresCase() {
        userService.createUser("Naystar", "naystar@example.com", HASH);

        assertTrue(userService.findByEmail("Naystar@Example.com").isPresent());
    }

    // ---------- database: migration V2 ----------
    // These bypass the service on purpose, to prove the database enforces the rules
    // even if Java code forgets to.

    @Test
    void databaseRejectsUsernameDifferingOnlyByCase() {
        userRepository.saveAndFlush(new User("Naystar", "naystar@example.com", HASH));

        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(new User("naystar", "other@example.com", HASH)));
    }

    @Test
    void databaseRejectsEmailThatIsNotLowercase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(new User("Naystar", "Naystar@Example.com", HASH)));
    }
}