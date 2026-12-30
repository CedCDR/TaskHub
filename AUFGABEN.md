# TaskHub – Aufgabenliste

Stand: 30.12.2026 (A01–A11 erledigt, Phase 4 bis 6 neu)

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

Aktueller Stand: A01 bis A12 sind erledigt (147 Tests, alle grün). Weiter geht es mit Phase 5
(Anmeldung und Berechtigungen), beginnend mit A13.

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

## Phase 4 – Tests aufräumen

### A12 – Tests nach Klassen ordnen

Ziel: Die Ordner in `src/test/java` spiegeln `src/main/java`. Zu jeder Klasse gibt es **eine**
Testklasse im gleichen Paket, z. B. `org.taskhub.tasks.TaskController` →
`src/test/java/org/taskhub/tasks/TaskControllerTest.java`.

| Heute | Ziel |
|---|---|
| `org/taskhub/ApplicationContextTest` | bleibt |
| `org/taskhub/exception/GlobalExceptionHandlerTest` | bleibt |
| `org/taskhub/exception/ServiceExceptionsTest` | auflösen: Tests auf `users/UserServiceTest`, `tasks/TaskServiceTest`, `projects/ProjectServiceTest` verteilen. Was es dort schon gibt, nicht doppelt übernehmen. |
| `org/taskhub/UserControllerTest` | `org/taskhub/users/UserControllerTest` |
| `users/UserServiceTest` (Paket `users`) | `org/taskhub/users/UserServiceTest` |
| `org/taskhub/RoleControllerTest`, `RoleServiceTest` | `org/taskhub/roles/` |
| `org/taskhub/ProjectControllerTest` | `org/taskhub/projects/ProjectControllerTest` |
| `org/taskhub/ProjectServiceExtendedTest` + `projects/ProjectServiceTest` | zusammen in `org/taskhub/projects/ProjectServiceTest` |
| `org/taskhub/ProjectDtoTest` | `org/taskhub/projects/dto/ProjectDtoTest` |
| `org/taskhub/TaskControllerTest` + `TaskControllerAssignmentTest` + `TaskControllerFilterTest` | zusammen in `org/taskhub/tasks/TaskControllerTest` |
| `tasks/TaskServiceTest` + `tasks/TaskServiceCreateTest` + `org/taskhub/TasksByProjectTest` | zusammen in `org/taskhub/tasks/TaskServiceTest` |
| `org/taskhub/TaskRepositoryTest` | `org/taskhub/tasks/TaskRepositoryTest` |

**So gehst du vor:**
1. Vorher `./gradlew test` laufen lassen und die Anzahl der Tests notieren.
2. Klassen verschieben. In IntelliJ: Rechtsklick → Refactor → Move. Dann passt IntelliJ das `package`
   an, statt dass du es von Hand änderst.
3. Beim Zusammenführen doppelte Hilfsmethoden wie `task(...)` oder `user(...)` nur einmal behalten.
   Dasselbe gilt für Tests, die genau dasselbe prüfen (z. B. `assignLeadToProject` gibt es zweimal).
4. Große Testklassen gliedern mit `@Nested`: eine innere Klasse pro Methode oder Thema, z. B.
   `@Nested class CreateTask { ... }`. In IntelliJ wird das als aufklappbarer Baum angezeigt.
5. Danach wieder `./gradlew test`: gleich viele Tests minus die bewusst entfernten Duplikate, alles grün.

**Stichworte:** `@Nested`, Refactor → Move, Konvention „Testklasse im gleichen Paket“

**Warum gleiches Paket?** Tests im gleichen Paket dürfen auch auf package-private Methoden zugreifen.
Außerdem findet `@WebMvcTest` die `@SpringBootApplication` nur, wenn der Test unterhalb von
`org.taskhub` liegt.

---

## Phase 5 – Anmeldung, Berechtigungen und offene Anforderungen

Diese Phase setzt die Anforderungen aus der Fallstudie um, die noch fehlen: Anmelden und Abmelden,
Rollen, „nur berechtigte Projekte sehen“, Fortschritt anhand erledigter Aufgaben und Mandantenfähigkeit.

**Warum JWT?** Das Skript zeigt HTTP Basic nur als einfachen Einstieg und beschreibt Tokens im
`Authorization: Bearer …`-Header als üblichen Weg für APIs mit einem React-Frontend. Mit Basic gibt es
kein echtes Abmelden, und das Passwort ginge bei jedem Request mit. Ein JWT ist signiert und
zustandslos, deshalb kann es jeder Server ohne gemeinsame Sitzung prüfen.

**Tests dieser Phase** liegen in `aufgaben-tests/phase4/org/taskhub/...`, sortiert nach der
Ordnerstruktur aus A12.
- Gibt es die Testklasse bei dir noch nicht (z. B. `AuthIntegrationTest`): komplett kopieren.
- Gibt es sie schon (z. B. `ProjectControllerTest`): Die Datei enthält nur die neuen Tests, gruppiert
  als `@Nested class A15_...`. Übernimm diese inneren Klassen (und fehlende `@Mock`s oder Hilfsmethoden)
  in deine Testklasse.

**Was mit deinen alten Tests passiert:**
- Ab A14 verlangt jeder Endpunkt einen Login. Alle alten `@WebMvcTest`-Klassen bekommen dann
  **401**. Lösung: `@WithMockUser(roles = "ADMIN")` an die Testklasse schreiben, auch an
  `GlobalExceptionHandlerTest`. Als Admin darf man ab A15 alles, die alten Tests bleiben also gültig.
- Ab A16 ruft `GET /api/v1/projects` andere Service-Methoden auf. Die drei alten GET-Tests im
  `ProjectControllerTest` ersetzt du durch `A16_Sichtbarkeit`. Der alte `createTask`-Test im
  `TaskControllerTest` mockt dann `createTask(any(TaskCreateDto.class), any())`.

---

### A13 – Start-Daten und `UserDetailsService`

Ohne Nutzer in der Datenbank kann sich niemand anmelden. Und weil ab A15 nur Admins Nutzer anlegen
dürfen, muss beim Start ein Admin entstehen.

**1. `src/main/resources/application.properties`** anlegen (gibt es noch nicht):

```properties
taskhub.jwt.secret=${TASKHUB_JWT_SECRET:dev-secret-nur-fuer-lokal-mindestens-32-zeichen-lang}
taskhub.jwt.expiration-minutes=60
taskhub.admin.email=admin@taskhub.local
taskhub.admin.password=${TASKHUB_ADMIN_PASSWORD:admin123}
```

`${NAME:standard}` heißt: Nimm die Umgebungsvariable `NAME`, und falls es sie nicht gibt, den Standardwert.
Dein Repository ist öffentlich, also stehen hier nur Werte für die lokale Entwicklung. Echte Geheimnisse
kommen über Umgebungsvariablen.

**2. `RoleRepository.findByName(String name)`** → `Optional<Role>`

**3. `org.taskhub.config.DataInitializer`** (`@Component`, implementiert `CommandLineRunner`). Läuft
einmal beim Start:
- Legt die Rollen `ADMIN`, `PROJECT_LEAD`, `EMPLOYEE` an, falls es sie noch nicht gibt.
- Legt einen Admin mit E-Mail und Passwort aus den Properties an (Passwort mit dem `PasswordEncoder`
  hashen, Rolle `ADMIN`), falls es noch keinen Nutzer mit dieser E-Mail gibt.
- Jeder Start muss funktionieren, auch der zweite. Nichts darf doppelt angelegt werden.

**4. `org.taskhub.security.TaskHubUserDetailsService`** (`@Service`, implementiert
`UserDetailsService`). `loadUserByUsername(String email)`:
- Nutzer per E-Mail laden. Gibt es ihn nicht → `UsernameNotFoundException`. Spring Security erwartet
  genau diese Exception, nicht deine `ResourceNotFoundException`.
- Zurück kommt ein Spring-`UserDetails` mit E-Mail, Passwort-Hash und den Rollennamen. Das Präfix
  `ROLE_` hängt der Builder von Spring selbst an, wenn du `.roles(...)` benutzt.

Achtung, Namenskonflikt: Spring hat auch eine Klasse `User`
(`org.springframework.security.core.userdetails.User`). Eine von beiden musst du voll qualifiziert
schreiben.

**Tests:**
- `aufgaben-tests/phase4/org/taskhub/security/TaskHubUserDetailsServiceTest.java`
- Die Start-Daten prüft `AuthIntegrationTest` in der inneren Klasse `A13_StartDaten`. Die Datei
  kompiliert erst mit der Abhängigkeit aus A14, kopiere sie deshalb dort.

**Stichworte:** `CommandLineRunner`, `@Value("${...}")`, `UserDetailsService`, `User.withUsername(...)`

---

### A14 – Login mit JWT

**Abhängigkeit** in `build.gradle` (so heißt der Starter in Spring Boot 4):

```gradle
implementation 'org.springframework.boot:spring-boot-starter-security-oauth2-resource-server'
```

Spring prüft eingehende JWTs damit selbst. Einen eigenen Filter und die Bibliothek `jjwt` brauchst du
nicht, auch wenn viele Tutorials das so machen.

**`SecurityConfig` umbauen:**
- Zwei Beans `JwtEncoder` und `JwtDecoder` mit **demselben** geheimen Schlüssel aus
  `taskhub.jwt.secret`, Algorithmus HS256.
  Stichworte: `SecretKeySpec(bytes, "HmacSHA256")`, `NimbusJwtEncoder(new ImmutableSecret<>(key))`,
  `NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256)`
- Filterkette: CSRF aus, Sessions `STATELESS`, `POST /api/v1/auth/login` für alle erlaubt, alles andere
  nur mit Login, `oauth2ResourceServer(... jwt ...)`.
- Rollen aus dem Token: Spring soll die Liste im Claim `roles` lesen und `ROLE_` davorsetzen.
  Stichworte: `JwtGrantedAuthoritiesConverter` (`setAuthoritiesClaimName`, `setAuthorityPrefix`),
  `JwtAuthenticationConverter`.

**`org.taskhub.security.AuthConfig`**: eine **eigene** Konfigurationsklasse mit einer Bean
`AuthenticationManager`, aufgebaut aus deinem `UserDetailsService` und dem `PasswordEncoder`
(`DaoAuthenticationProvider` + `ProviderManager`). Warum nicht in `SecurityConfig`? Deine
`@WebMvcTest`s importieren `SecurityConfig`, laden aber keine Services. Läge der
`AuthenticationManager` dort, würde er einen `UserDetailsService` verlangen, den es im Test nicht gibt.

**`org.taskhub.security.TokenService`** (`@Service`): `String createToken(Authentication auth)` baut ein
JWT mit
- `iss` = `"taskhub"`, `sub` = E-Mail (`auth.getName()`)
- `roles` = Liste der Rollen **ohne** `ROLE_`, z. B. `["ADMIN"]`
- `iat` = jetzt, `exp` = jetzt + `taskhub.jwt.expiration-minutes`

Im Header muss HS256 stehen (`JwsHeader.with(MacAlgorithm.HS256)`). Ohne diese Angabe versucht der
Encoder RS256, und das scheitert.

**`org.taskhub.security.AuthController`**, `POST /api/v1/auth/login`:

| | |
|---|---|
| Request | `LoginRequestDto(String email, String password)`, beide `@NotBlank` |
| Ablauf | `authenticationManager.authenticate(...)` mit E-Mail und Passwort, dann Token erzeugen |
| 200 | `LoginResponseDto(String token, String tokenType, long expiresIn)`: `tokenType` = `"Bearer"`, `expiresIn` in Sekunden |
| 401 | falsche E-Mail oder falsches Passwort |
| 400 | ungültiger Body |

DTOs in `org.taskhub.security.dto`.

**Falle:** Bei falschem Passwort wirft der `AuthenticationManager` eine `BadCredentialsException`. Das
ist eine `RuntimeException`, also landet sie in deinem 500er-Handler. Ergänze im
`GlobalExceptionHandler` einen Handler für `AuthenticationException` → **401**. Im Body steht nur „E-Mail
oder Passwort falsch“, ohne zu verraten, welches von beiden.

**Abmelden** braucht keinen Endpunkt: Das Frontend löscht das Token. Das Token bleibt aber gültig, bis
es abläuft. Darum ist die Laufzeit kurz. Diese Einschränkung gehört in deine Dokumentation.

**Ausprobieren:**
```bash
curl -s -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"email":"admin@taskhub.local","password":"admin123"}'
```
```bash
curl -s localhost:8080/api/v1/projects -H "Authorization: Bearer <token>"
```
Das Token kannst du auf jwt.io dekodieren und den Inhalt ansehen. Ein Grund mehr, nie Geheimnisse
hineinzuschreiben.

**Tests:**
- `aufgaben-tests/phase4/org/taskhub/security/AuthIntegrationTest.java`: startet die ganze App
  (`@SpringBootTest`) und benutzt sie wie ein Client
- `aufgaben-tests/phase4/org/taskhub/users/UserControllerTest.java`, Klasse `A14_OhneLogin`
- Danach die alten Controller-Tests mit `@WithMockUser(roles = "ADMIN")` versehen (siehe oben)

**Stichworte:** Bearer Token, JWT-Claims, `SessionCreationPolicy.STATELESS`, 401 vs. 403

---

### A15 – Rollen prüfen mit `@PreAuthorize`

`@EnableMethodSecurity` an die `SecurityConfig`, dann die Regeln direkt an die Controller-Methoden
schreiben, wie im Skript (Lernzyklus 2.4).

| Wer | Darf zusätzlich |
|---|---|
| alle Angemeldeten | alle `GET`s, alles an Tasks |
| `ADMIN` oder `PROJECT_LEAD` | Projekte anlegen, löschen, Status ändern (= archivieren), Leitung und Mitglieder setzen/entfernen |
| nur `ADMIN` | Nutzer anlegen und löschen, Rollen vergeben/entziehen, Rollen anlegen |

Stichworte: `@PreAuthorize("hasRole('ADMIN')")`, `hasAnyRole('ADMIN', 'PROJECT_LEAD')`

**Archivieren:** Das deckt dein vorhandenes `PATCH /projects/{id}/progress` mit `COMPLETED` bzw.
`INACTIVE` ab. `isActive` wird dabei schon richtig gesetzt.

**Falle:** Ohne Recht wirft Spring eine `AccessDeniedException`, auch das ist eine
`RuntimeException` und würde zu 500. Ergänze im `GlobalExceptionHandler` einen Handler für
`org.springframework.security.access.AccessDeniedException` → **403**.

**Tests:**
- `aufgaben-tests/phase4/org/taskhub/users/UserControllerTest.java`, Klassen `A15_*`
- `aufgaben-tests/phase4/org/taskhub/roles/RoleControllerTest.java`
- `aufgaben-tests/phase4/org/taskhub/projects/ProjectControllerTest.java`, Klassen `A15_*`

---

### A16 – Nur berechtigte Projekte sehen, Tasks nur als Mitglied anlegen

Anforderung: „Als Benutzer:in möchte ich nur die Projekte sehen, für die ich berechtigt bin.“ Ein Admin
sieht alles, alle anderen nur Projekte, in denen sie Mitglied sind.

**Hilfsmethoden an den Entities:**
- `User.hasRole(String roleName)`
- `Project.hasMember(Long userId)`: über die **ID** vergleichen. `User` hat kein `equals()`, also hilft
  `assignedUsers.contains(user)` nicht zuverlässig.

**Repository:** `ProjectRepository.findByAssignedUsersId(Long userId)`. Spring Data kann auch durch
Collections hindurch ableiten.

**`ProjectService`:**

| Methode | Verhalten |
|---|---|
| `List<Project> getVisibleProjects(String email)` | Nutzer per E-Mail laden (fehlt → 404). Admin → alle Projekte. Sonst nur seine. |
| `Project getVisibleProject(Long projectId, String email)` | Projekt laden (fehlt → 404). Weder Admin noch Mitglied → `AccessDeniedException` (→ 403). |

**`ProjectController`:** `GET /projects` und `GET /projects/{id}` bekommen einen Parameter
`Authentication authentication`. `authentication.getName()` ist die E-Mail: Im JWT steht sie als `sub`,
und in Tests setzt `@WithMockUser(username = ...)` sie.

**Tasks anlegen** (offener Punkt aus A04): `TaskService.createTask(TaskCreateDto dto, String creatorEmail)`
- Hat das DTO eine `projectId`: Der anlegende Nutzer muss Admin oder Mitglied sein, sonst
  `AccessDeniedException`. Nutzer oder Projekt fehlt → 404.
- Ohne `projectId` gibt es nichts zu prüfen.
- Danach ruft die Methode einfach dein vorhandenes `createTask(dto)` auf. Deine A04-Tests bleiben so
  unverändert.
- `TaskController.createTask` gibt `authentication.getName()` mit.

**Tests:**
- `aufgaben-tests/phase4/org/taskhub/users/UserTest.java` und `projects/ProjectTest.java` (reine
  Java-Tests ohne Spring)
- `projects/ProjectRepositoryTest.java`, Klasse `A16_ProjekteEinesNutzers`
- `projects/ProjectServiceTest.java`, Klasse `A16_Sichtbarkeit`
- `projects/ProjectControllerTest.java`, Klasse `A16_Sichtbarkeit`
- `tasks/TaskServiceTest.java` und `tasks/TaskControllerTest.java`

---

### A17 – Projektfortschritt aus erledigten Tasks

Anforderung: „Als Projektleiter möchte ich den Fortschritt eines Projekts anhand erledigter Aufgaben
sehen können.“

- `TaskRepository`: `long countByProjectId(Long projectId)` und
  `long countByProjectIdAndProgress(Long projectId, TaskProgress progress)`
- `org.taskhub.projects.dto.ProjectStatisticsDto(long totalTasks, long doneTasks, int percentDone)`
- `ProjectService.getProjectStatistics(Long projectId)`: Projekt fehlt → 404, dann wird **nichts**
  gezählt (Muster aus A10: `existsById`). `percentDone` wird abgerundet (2 von 3 → 66). Ohne Tasks ist
  es 0, also keine Division durch 0.
- Der `ProjectService` bekommt dafür das `TaskRepository` dazu.
- `GET /api/v1/projects/{id}/statistics` → 200 mit dem DTO

**Tests:**
- `aufgaben-tests/phase4/org/taskhub/tasks/TaskRepositoryTest.java`, Klasse `A17_Zaehlen`
- `projects/ProjectServiceTest.java`, Klasse `A17_Statistik`
- `projects/ProjectControllerTest.java`, Klasse `A17_Statistik`

**Für das Frontend:** Daraus lässt sich ein Fortschrittsbalken bauen. Der Status `DONE` entspricht
„erledigt“ aus der Aufgabenstellung, `IN_PROGRESS` entspricht „in Bearbeitung“.

---

### A18 – Mandantenfähigkeit vorbereiten

Anforderung: Die Anwendung soll „mandantenfähig vorbereitet“ sein. Ein Mandant (englisch *tenant*) ist
z. B. ein Kunde, dessen Daten von denen anderer Kunden getrennt sind. „Vorbereitet“ heißt: Das
Datenmodell kann es, die volle Trennung kommt später.

- Neue Entity `org.taskhub.tenants.Tenant`: `id`, `name` (nicht leer, eindeutig). Dazu ein
  `TenantRepository`.
- `User` und `Project` bekommen je ein Feld `tenant` (`@ManyToOne`, darf vorerst `null` sein).
- `ProjectRepository.findByTenantId(Long tenantId)`

**Test:** `aufgaben-tests/phase4/org/taskhub/projects/ProjectRepositoryTest.java`, Klasse `A18_Mandanten`

**Nächste Schritte (ohne Tests, gut für die Dokumentation):** Die Mandanten-ID als Claim ins JWT,
`getVisibleProjects` zusätzlich nach Mandant filtern, `createProject` setzt den Mandanten des Erstellers.

---

## Phase 6 – Danach (ohne Tests)

Sag Bescheid, wenn du für eine davon Tests willst.

- **`responsibleUserId` prüfen:** Beim Anlegen und Zuweisen muss der Verantwortliche Mitglied des
  Projekts sein.
- **Tasks nur aus eigenen Projekten:** `GET /api/v1/tasks` liefert noch alle Tasks, auch aus fremden
  Projekten.
- **`projectNumber` eindeutig in der DB:** `@Column(unique = true)` als Sicherheitsnetz gegen zwei
  gleichzeitige Requests (Race Condition). Bei `email` gibt es das schon.
- **`Date` → `LocalDate`** für `dueDate`: `java.util.Date` ist veraltet und macht im JSON Ärger.
- **Kommentare an Tasks** (steht im UML): Entität `Comment`, Endpunkte unter `/api/v1/tasks/{id}/comments`.
- **Tasks eines Users:** `GET /api/v1/users/{id}/tasks`.
- **`@Transactional`** an Service-Methoden: Was bringt es und wann braucht man es? Ein Beispiel hast du
  schon gesehen: `user.getRoles()` außerhalb einer Transaktion wirft eine `LazyInitializationException`.
  In Requests verhindert das „Open Session in View“, das Spring Boot standardmäßig einschaltet. Lies nach,
  warum viele es abschalten.
- **H2-Konsole und Datei-Datenbank:** `spring.h2.console.enabled=true`, Datenbank als Datei statt nur im
  Speicher. Mit Security musst du `/h2-console/**` freigeben und `frameOptions` auf `sameOrigin` setzen.
