# TaskHub – Aufgabenliste

Stand: 22.12.2026 (nach Tag 10)

Diese Liste ist für dich zum selbst Programmieren. Jede Aufgabe beschreibt **was** gebaut werden soll,
nicht **wie**. Zu jeder Aufgabe gibt es fertige Tests, die du bestehen musst.

## So arbeitest du mit den Tests

Die neuen Tests liegen in `aufgaben-tests/` und **nicht** in `src/test/java`. Sie benutzen Klassen und
Methoden, die es noch nicht gibt. Lägen sie schon in `src/test/java`, würde kein einziger Test mehr
kompilieren, auch deine alten nicht.

Ablauf pro Aufgabe:

1. Testdatei(en) der Aufgabe von `aufgaben-tests/org/taskhub/...` nach `src/test/java/org/taskhub/...`
   kopieren (gleicher Unterordner, z. B. in IntelliJ per Drag & Drop).
2. Lesen, was die Tests erwarten. Die Tests sind Teil der Spezifikation.
3. Implementieren, bis alles grün ist:
   ```bash
   ./gradlew test
   ```
   Einzelne Testklasse:
   ```bash
   ./gradlew test --tests 'org.taskhub.tasks.TaskServiceCreateTest'
   ```
4. Commit.

Regeln:
- Tests nicht ändern, damit sie grün werden. Wenn ein Test deiner Meinung nach falsch ist, frag nach.
- Wenn du feststeckst: erst fragen „Was ist der nächste Schritt?“ / „Welches Konzept brauche ich hier?“,
  Code nur als letzte Option.
- Die Reihenfolge ist wichtig: spätere Tests nutzen z. B. die Exceptions aus A03.

Aktueller Stand: 51 Tests, **2 rot** (`UserServiceTest.removeRoleFromUser_*`). Außerdem startet die App
nicht (siehe A01).

---

## Phase 0 – Fundament reparieren

### A01 – Die App startet überhaupt

**Problem:** Die Anwendung startet aktuell nicht. Es gibt zwei Ursachen:

1. `Main` startet Spring gar nicht. Die Methode gibt nur „Hello and welcome!“ aus (IntelliJ-Vorlage).
2. `UserRepository` hat `existsByEmail` und `findByEmail`. Spring Data leitet die Abfrage aus dem
   Methodennamen ab. Das Feld in `User` heißt aber `email`, nicht `mail`. Fehler beim Start:
   `No property 'mail' found for type 'User'`.
   Deine bisherigen Tests merken das nicht, weil dort das Repository gemockt ist.

**Was du änderst:**

| Klasse | Änderung |
|---|---|
| `Main` | Klassische `public static void main(String[] args)`, die die Spring-Anwendung startet. IntelliJ-Kommentare raus. |
| `UserRepository` | Methoden so umbenennen, dass Spring sie auflösen kann (`existsBy…`, `findBy…` passend zum Feld `email`). |
| `UserService` | Aufruf anpassen. |
| `UserServiceTest` (alt) | Das `when(userRepository.existsByMail(...))` auf den neuen Namen anpassen. |

**Test:** `aufgaben-tests/org/taskhub/ApplicationContextTest.java`

**Manuell prüfen:** `./gradlew bootRun` starten und `http://localhost:8080/api/v1/users` im Browser
öffnen. Erwartet wird `[]`.

**Stichworte:** `SpringApplication.run`, Spring Data „Derived Query Methods“

---

### A02 – `removeRoleFromUser` reparieren

**Problem:** Die 2 roten Tests in `UserServiceTest` (`removeRoleFromUser_ReducesSizeOfRoles`,
`removeRoleFromUser_DoesNothing_WhenRoleDoesntExist`). Dein Service lädt die Rolle zuerst aus dem
`RoleRepository`. Das ist aber gar nicht nötig: Die Rollen des Users hängen schon am User.

**Gewünschtes Verhalten von `UserService.removeRoleFromUser(userId, roleId)`:**
- User laden. Gibt es ihn nicht, wird eine Exception mit „User nicht gefunden“ geworfen.
- Aus den Rollen **des Users** die Rolle mit dieser `roleId` entfernen.
- Hat der User die Rolle nicht, passiert nichts (keine Exception).
- User speichern und zurückgeben.
- Das `RoleRepository` wird dafür nicht benutzt.

**Test:** Keine neuen. Die 2 bestehenden roten Tests müssen grün werden.

**Stichworte:** `Collection.removeIf`

---

### A03 – Eigene Exceptions und richtige HTTP-Statuscodes

**Problem:** Der `GlobalExceptionHandler` macht aus **jeder** `RuntimeException` einen 404. Folgen:
- „E-Mail ist bereits vergeben“ kommt als 404 zurück, richtig wäre 409 Conflict.
- Ein echter Programmierfehler (z. B. `NullPointerException`) kommt auch als 404 zurück.

**Was du baust:**

| Klasse (Paket `org.taskhub.exception`) | Beschreibung |
|---|---|
| `ResourceNotFoundException` | erbt von `RuntimeException`, Konstruktor mit `String message` |
| `ConflictException` | erbt von `RuntimeException`, Konstruktor mit `String message` |
| `GlobalExceptionHandler` | 3 Handler: `ResourceNotFoundException` → **404** mit Message als Body · `ConflictException` → **409** mit Message als Body · jede andere `RuntimeException` → **500**. Die interne Message darf **nicht** im Body stehen, z. B. nur „Interner Serverfehler“. |

Danach in **allen drei Services** (`UserService`, `TaskService`, `ProjectService`):
- Jedes „… nicht gefunden …“ wirft `ResourceNotFoundException`.
- „E-Mail ist bereits vergeben“ wirft `ConflictException`.

**Alte Tests anpassen:** In `UserControllerTest` wird an mehreren Stellen
`thenThrow(new RuntimeException("User nicht gefunden..."))` bzw. `doThrow(new RuntimeException(...))`
gemockt und ein 404 erwartet. Nach dieser Aufgabe wäre das ein 500. Ersetze dort `RuntimeException`
durch `ResourceNotFoundException`. Die Tests in den alten Service-Tests mit
`assertThrows(RuntimeException.class, ...)` bleiben grün (Vererbung).

**Tests:**
- `aufgaben-tests/org/taskhub/exception/GlobalExceptionHandlerTest.java`
- `aufgaben-tests/org/taskhub/exception/ServiceExceptionsTest.java`

**Stichworte:** `@ExceptionHandler`, welcher Handler greift bei Vererbung (der spezifischste),
`HttpStatus.CONFLICT`

---

## Phase 1 – Tasks fertigstellen

### A04 – `TaskService.createTask` mit DTO

Ein Task kann beim Anlegen direkt einem Projekt und einem verantwortlichen Nutzer zugeordnet werden.
Beides ist optional.

**DTO:** `TaskCreateDto` bekommt zwei weitere Felder, genau in dieser Reihenfolge (die Tests rufen den
Konstruktor so auf):

| Feld | Typ | Pflicht |
|---|---|---|
| `name` | `String` | ja (`@NotBlank`) |
| `description` | `String` | nein |
| `dueDate` | `Date` | nein |
| `projectId` | `Long` | nein |
| `responsibleUserId` | `Long` | nein |

Nur **IDs**, keine Entities. Ein Request-DTO enthält nie `User` oder `Project`.

**Was du änderst:**

`TaskService.createTask(TaskCreateDto dto)` ersetzt `createTask(Task)`:
- Erzeugt eine **neue** `Task`-Entität und übernimmt `name`, `description`, `dueDate` aus dem DTO.
Unterscheide zwei Fälle:
- **ID ist `null`** (Client hat nichts angegeben): völlig in Ordnung, Feld einfach überspringen.
- **ID ist angegeben, aber in der DB gibt es keinen Datensatz dazu**: `ResourceNotFoundException`.

| `projectId` | `responsibleUserId` | Ergebnis |
|---|---|---|
| `null` | `null` | Task ohne Projekt und Nutzer, `UNASSIGNED`. User-/Projekt-Repository werden gar nicht gefragt. |
| existiert | `null` | Projekt gesetzt, Status bleibt `UNASSIGNED` |
| `null` | existiert | Nutzer gesetzt, Status `ASSIGNED` (dieselbe Regel wie in `assignUserToTask`) |
| existiert | existiert | beides gesetzt, `ASSIGNED` |
| existiert nicht | egal | `ResourceNotFoundException`, **nichts gespeichert** |
| egal | existiert nicht | `ResourceNotFoundException`, **nichts gespeichert** |

„Nichts gespeichert“ heißt: erst alles laden, ganz am Ende einmal `save()`.
- Speichert über das Repository und gibt **das Ergebnis von `save()`** zurück (nur das hat die ID aus
  der DB).

**Tipp:** Das Laden mit `orElseThrow` steht schon in `assignUserToTask` und `assignTaskToProject`.
Lager es in private Methoden aus (z. B. `findUserOrThrow(Long id)`), statt es ein drittes Mal zu
schreiben.

**Noch nicht:** Ob der Nutzer, der den Task anlegt, Mitglied des Projekts ist, prüfen wir erst, wenn es
einen Login gibt (Phase 4). Der anlegende Nutzer kommt dann aus dem Login, nie aus dem DTO.

**Alte Tests anpassen:** `TaskServiceTest.createTask_CreatesAndReturnsUnassignedTask` löschen, er
ruft die alte Signatur auf. Der neue Test deckt das ab.

**Test:** `aufgaben-tests/org/taskhub/tasks/TaskServiceCreateTest.java`

**Stichworte:** `ArgumentCaptor` (im Test benutzt, lohnt sich anzusehen)

---

### A05 – TaskController: Erstellen und Löschen

Bisher hat der `TaskController` nur die beiden GETs.

| Methode | Pfad | Request | Erfolg | Fehler |
|---|---|---|---|---|
| POST | `/api/v1/tasks` | Body `TaskCreateDto` (validiert) | **201**, Header `Location: /api/v1/tasks/{id}`, Body `TaskDetailDto` | 400 bei leerem/fehlendem Namen, dann wird der Service **nicht** aufgerufen |
| DELETE | `/api/v1/tasks/{id}` | – | **204** ohne Body | 404 |

Vorbild: `UserController.createUser` / `deleteUser`.

**Test:** `aufgaben-tests/org/taskhub/tasks/TaskControllerTest.java`. Enthält auch Tests für deine
GET-Endpunkte. Die sollten sofort grün sein. Das ist dein erster Controller-Test für Tasks.

---

### A06 – TaskController: Fortschritt, Verantwortlicher, Projekt

**Neues DTO** `org.taskhub.tasks.dto.TaskProgressUpdateDto`: ein Record mit einem Feld
`progress` (Typ `TaskProgress`, darf nicht null sein).

**Service:** `TaskService.removeTaskFromProject(Long taskId)` wieder einkommentieren
(Task laden, Projekt auf `null`, speichern). Den auskommentierten Test in `TaskServiceTest` auch.

**Endpunkte** (Antwort jeweils **200** mit `TaskDetailDto`):

| Methode | Pfad | Request | Service-Methode |
|---|---|---|---|
| PATCH | `/api/v1/tasks/{id}/progress` | Body `{"progress":"IN_PROGRESS"}` | `updateTaskProgress` |
| PUT | `/api/v1/tasks/{taskId}/assignee/{userId}` | – | `assignUserToTask` |
| DELETE | `/api/v1/tasks/{taskId}/assignee` | – | `removeUserFromTask` |
| PUT | `/api/v1/tasks/{taskId}/project/{projectId}` | – | `addTaskToProject` |
| DELETE | `/api/v1/tasks/{taskId}/project` | – | `removeTaskFromProject` |

Fehlender `progress` → 400, ohne Service-Aufruf. Nicht gefundene IDs → 404.

**Test:** `aufgaben-tests/org/taskhub/tasks/TaskControllerAssignmentTest.java`

**Stichworte:** `@PatchMapping` vs. `@PutMapping` – wann was?

---

## Phase 2 – Projekte

### A07 – Projekt-DTOs und Hilfsmethoden an `Project`

**An der Entität `Project`:**
- `addUser(User user)` fügt den User zu `assignedUsers` hinzu.
- `removeUser(User user)` entfernt ihn wieder.
  (Wie `addRole` / `removeRole` bei `User`.)

**Neue Records im Paket `org.taskhub.projects.dto`** (Feldnamen und Reihenfolge genau so, die Tests
greifen darauf zu):

| Record | Felder | Bemerkung |
|---|---|---|
| `ProjectCreateDto` | `String name` (nicht leer), `Long projectNumber` (nicht null), `Long projectLeadId` (optional), `Set<Long> assignedUserIds` (optional). Genau diese Reihenfolge. | für POST |
| `ProjectProgressUpdateDto` | `ProjectProgress progress` (nicht null) | für PATCH |
| `ProjectSummaryDto` | `Long id`, `String name`, `Long projectNumber`, `ProjectProgress progress`, `UserSummaryDto projectLead` | + `static fromEntity(Project)` · für Listen, **ohne** Mitarbeiter |
| `ProjectDetailDto` | `Long id`, `String name`, `Long projectNumber`, `Boolean isActive`, `ProjectProgress progress`, `UserSummaryDto projectLead`, `List<UserSummaryDto> assignedUsers` | + `static fromEntity(Project)` |

`projectLead` ist `null`, wenn es keine Projektleitung gibt (siehe `TaskDetailDto` für das Muster).
`assignedUsers` ist nie `null`, höchstens leer.

**Test:** `aufgaben-tests/org/taskhub/projects/ProjectDtoTest.java`

---

### A08 – ProjectService vervollständigen

| Methode | Verhalten |
|---|---|
| `getAllProjects()` | Umbenennung von `getAllTasks()`. Der Name ist ein Copy-Paste-Fehler. |
| `createProject(ProjectCreateDto dto)` | Ersetzt `createProject(Project)`. Details siehe unten. |
| `assignLeadToProject(Long projectId, Long userId)` | Gibt es schon. **Neu:** Die Leitung wird zusätzlich als Mitglied hinzugefügt. |
| `addUserToProject(Long projectId, Long userId)` | Projekt und User laden (fehlt einer → `ResourceNotFoundException` mit „Projekt nicht gefunden“ bzw. „User nicht gefunden“), User hinzufügen, speichern, zurückgeben. |
| `removeUserFromProject(Long projectId, Long userId)` | Projekt laden (fehlt → 404-Exception). Den User mit dieser ID aus `assignedUsers` entfernen. Ist er nicht drin, passiert nichts. Speichern, zurückgeben. |

**`createProject` im Detail**, in dieser Reihenfolge:

1. Projektnummer schon vergeben → `ConflictException`. Dann wird **kein** User geladen und nichts
   gespeichert.
2. Neues `Project` mit name, projectNumber, `progress = ACTIVE`, `isActive = true`.
3. `projectLeadId` gesetzt → User mit `findById` laden (fehlt → `ResourceNotFoundException`), als Leitung
   setzen **und** als Mitglied hinzufügen.
4. `assignedUserIds` nicht `null` und nicht leer → alle mit **einer** Abfrage laden:
   `userRepository.findAllById(ids)`. Achtung: `findAllById` wirft keine Exception, sondern liefert nur
   die gefundenen User. Kommen weniger zurück, als IDs angefragt wurden, fehlt einer →
   `ResourceNotFoundException`. Sonst alle als Mitglieder hinzufügen.
5. Einmal `save()`, Ergebnis zurückgeben.

| `projectLeadId` | `assignedUserIds` | `assignedUsers` danach |
|---|---|---|
| `null` | `null` oder leer | leer, `userRepository` wird nicht benutzt |
| 5 | `null` | {5} |
| `null` | {2, 3} | {2, 3} |
| 2 | {2, 3} | {2, 3}, die Leitung steht nicht doppelt drin (`assignedUsers` ist ein `Set`) |
| 5 | {2, 3} | {2, 3, 5} |

**Dafür brauchst du:** eine Repository-Methode, die prüft, ob es eine Projektnummer schon gibt (Muster
wie in A01).

**Alte Tests anpassen:** `ProjectServiceTest.createProject_CreatesAndReturnsActiveProject` löschen
(alte Signatur).

**Test:** `aufgaben-tests/org/taskhub/projects/ProjectServiceExtendedTest.java`

**Nebenbei:** Die Einrückung in `ProjectService` ist durcheinander (Strg+Alt+L in IntelliJ).

---

### A09 – ProjectController

Neue Klasse `org.taskhub.projects.ProjectController`, Basis-Pfad `/api/v1/projects`.

| Methode | Pfad | Request | Erfolg |
|---|---|---|---|
| GET | `/{id}` | – | 200, `ProjectDetailDto` |
| GET | `/` | – | 200, `List<ProjectSummaryDto>` |
| POST | `/` | Body `ProjectCreateDto` (validiert) | 201, `Location: /api/v1/projects/{id}`, `ProjectDetailDto` |
| DELETE | `/{id}` | – | 204 |
| PATCH | `/{id}/progress` | Body `ProjectProgressUpdateDto` (validiert) | 200, `ProjectDetailDto` |
| PUT | `/{id}/lead/{userId}` | – | 200, `ProjectDetailDto` |
| DELETE | `/{id}/lead` | – | 200, `ProjectDetailDto` |
| PUT | `/{id}/users/{userId}` | – | 200, `ProjectDetailDto` |
| DELETE | `/{id}/users/{userId}` | – | 200, `ProjectDetailDto` |

Ungültige Bodies → 400. Die 404- und 409-Fälle erledigt dein `GlobalExceptionHandler` aus A03.

**Test:** `aufgaben-tests/org/taskhub/projects/ProjectControllerTest.java`

---

### A10 – Tasks eines Projekts abfragen

Ziel: `GET /api/v1/tasks?projectId=1` liefert nur die Tasks von Projekt 1. Ohne Parameter kommen wie
bisher alle.

| Klasse | Änderung |
|---|---|
| `TaskRepository` | `List<Task> findByProjectId(Long projectId)` (Spring Data leitet das ab) |
| `TaskService` | `getTasksByProject(Long projectId)`: Gibt es das Projekt nicht → `ResourceNotFoundException` (das Task-Repository wird dann gar nicht gefragt). Sonst die Tasks aus dem Repository. |
| `TaskController` | `getAllProjects` bekommt einen **optionalen** Query-Parameter `projectId`. |

**Warum über das Repository und nicht `project.getTasks()`?** Im UML hat `Project` eine Task-Liste.
Die Beziehung ist aktuell aber nur einseitig (`Task` → `Project`). Eine Abfrage ist einfacher als eine
bidirektionale Beziehung, die man an beiden Seiten synchron halten muss.

**Tests:**
- `aufgaben-tests/org/taskhub/tasks/TaskRepositoryTest.java`: dein erster `@DataJpaTest`, läuft gegen
  eine echte H2-Datenbank. Schau ihn dir an.
- `aufgaben-tests/org/taskhub/tasks/TasksByProjectTest.java`
- `aufgaben-tests/org/taskhub/tasks/TaskControllerFilterTest.java`

**Stichworte:** `@RequestParam(required = false)`, `@DataJpaTest`, `TestEntityManager`

---

## Phase 3 – Rollen

### A11 – RoleService und RoleController

Im UML gibt es `RoleService` und `RoleController`, im Code fehlen sie noch. Ohne sie kann man keine
Rollen anlegen, die man dann per `PUT /api/v1/users/{id}/roles/{roleId}` zuweist.

| Klasse | Inhalt |
|---|---|
| `RoleRepository` | Methode, die prüft, ob es einen Rollennamen schon gibt |
| `org.taskhub.roles.dto.RoleCreateDto` | Record: `String name` (nicht leer) |
| `org.taskhub.roles.dto.RoleDto` | Record: `Long id`, `String name` + `static fromEntity(Role)` |
| `RoleService` | `getAllRoles()` · `createRole(RoleCreateDto dto)`: Name **trimmen und in Großbuchstaben** umwandeln (`" admin "` → `"ADMIN"`). Gibt es den Namen schon → `ConflictException`, nichts speichern. Sonst speichern und zurückgeben. |
| `RoleController` | `/api/v1/roles` · GET → 200 `List<RoleDto>` · POST (validiert) → 201, `Location: /api/v1/roles/{id}`, `RoleDto` |

`UserRoleUpdateDto` wird nirgends benutzt. Löschen oder später verwenden, deine Entscheidung.

**Tests:**
- `aufgaben-tests/org/taskhub/roles/RoleServiceTest.java`
- `aufgaben-tests/org/taskhub/roles/RoleControllerTest.java`

---

## Phase 4 – Danach (noch ohne Tests)

Sag Bescheid, wenn du hier ankommst. Dann schreibe ich die Tests für die Aufgabe, die du dir aussuchst.

- **Login / Security:** Aktuell ist alles `permitAll()`. Optionen: HTTP Basic mit User aus der DB
  (`UserDetailsService`), danach JWT. Rollen (`ADMIN`, …) für Zugriffsregeln nutzen.
- **Berechtigung beim Task-Anlegen** (nach Login): Wer einen Task mit `projectId` anlegt, muss Mitglied
  des Projekts sein, sonst **403**. Den Nutzer liefert `@AuthenticationPrincipal`, nicht das DTO.
  Optional zusätzlich: Ein `responsibleUserId` muss ebenfalls Mitglied des Projekts sein.
- **`Date` → `LocalDate`** für `dueDate`: `java.util.Date` ist veraltet und macht im JSON Ärger.
- **Kommentare an Tasks** (steht im UML): Entität `Comment`, Endpunkte unter `/api/v1/tasks/{id}/comments`.
- **Tasks eines Users:** `GET /api/v1/users/{id}/tasks`.
- **`@Transactional`** an schreibenden Service-Methoden: Was bringt es und wann braucht man es?
- **`application.properties`:** H2-Konsole einschalten, Datenbank als Datei statt nur im Speicher.
- **Aufräumen:** Alte Tests aus den Paketen `tasks`, `projects`, `users` nach `org.taskhub.*`
  verschieben (wie die neuen), ungenutzte Imports entfernen.
