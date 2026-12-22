package org.taskhub;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Aufgabe A01
 *
 * Startet die komplette Anwendung (alle Beans, Repositories, H2-Datenbank).
 * Schlägt fehl, solange Spring eine Repository-Methode nicht auflösen kann
 * oder die Konfiguration fehlerhaft ist.
 */
@SpringBootTest
class ApplicationContextTest {

    @Test
    void contextLoads() {
        // Kein Code nötig: Der Test ist grün, wenn der Spring-Kontext fehlerfrei startet.
    }
}
