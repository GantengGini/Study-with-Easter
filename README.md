# StudywithEaster – AI-Powered Study Companion

**WIX1002 Fundamentals of Programming – Group Assignment / FOP Hackathon**
**Team:** Seia n friends  **Track:** Student Learning & Education

| Member | Matric / Email |
|---|---|
| Takagi Seia Gatisa | 25100991@siswa.um.edu.my |
| Easter Tan | 24203750@siswa.um.edu.my |
| Bima Athaya Mahardika | 25067296@siswa.um.edu.my |
| *(4th member)* | *(add here)* |

---

## 1. What it does

StudywithEaster is a Java desktop application with a **Swing GUI** that helps SPM students (Form 4 and 5) study. All logic (classes, business rules, plain-array storage, file I/O, custom exceptions) is in the Java backend (`StudyService` + `DataStore`); the Swing frontend calls the backend directly. A Scanner text-menu version (`--console`) uses the same backend.

- **Students** take shuffled multiple-choice quizzes with instant marking, track their history and averages, see a leaderboard, and generate progress reports.
- **Tutors** own subjects, build question banks (manually or with AI help), and generate class results reports.
- **Admins** manage accounts and subjects, generate a system report and read the AI log.

### AI features (all routed through `AIHelper.ask(String prompt)`)

| # | Feature | Who | Offline fallback when AI is unavailable |
|---|---|---|---|
| 1 | **AI Tutor** – ask any question about a subject; reply ends with a practice question | Student | Shows related questions from the question bank (keyword search) and the tutor's name |
| 2 | **Explain my mistakes** – after a quiz, the AI explains each wrong answer | Student | Shows the correct answer next to the student's answer |
| 3 | **Personalised study plan** – day-by-day plan based on the student's own quiz averages, days until exam and hours per day | Student | Rule-based offline plan that sorts subjects weakest-first |
| 4 | **AI question generator** – AI drafts MCQs on a topic; the tutor reviews and accepts each one | Tutor | Message telling the tutor to add questions manually |

Every AI reply shown to a user is saved in `data/ai_log.txt` (time, user, model, prompt, reply).

## 2. UN Sustainable Development Goal

**SDG 4 – Quality Education** (Target 4.3: equal access to quality tertiary education; Target 4.4: relevant skills).
Private tuition is expensive, and many students cannot get help outside class hours. StudywithEaster gives every student free, 24/7, personalised support: explanations, feedback on mistakes and a study plan built from their own results. Tutors save time building practice material, so students get more practice. Because every AI feature has an offline fallback, students without a stable internet connection can still practise and get feedback.

---

## 3. Setup instructions (for the evaluator)

### Requirements
- JDK 11 or newer (tested on JDK 25).
- Apache NetBeans 12+ (or any IDE). No external libraries are used.

### Open and run in NetBeans
1. **File → Open Project…** and select the `StudyBuddy` folder (the one with `pom.xml`). NetBeans recognises it as a Maven project.
2. (Optional, for AI) create `config.txt` – see below.
3. Right-click the project → **Run** (or press **F6**). If asked for a main class, choose `studybuddy.Main`.
4. The Output window prints `StudywithEaster is running at http://localhost:8080/` and your browser opens it. Log in with a sample account below, or click **Create account**. Press the red **Stop** button to shut the server down.

If port 8080 is busy, the next free port (8081, 8082, ...) is used; check the Output window. The server only accepts connections from your own computer.

Other versions: add `--swing` as a program argument (Project Properties → Run → Arguments) for the desktop window, or `--console` for the text menu.

**How the web frontend connects:** the browser runs `web/index.html`, `app.css` and `app.js`. The JavaScript sends requests to `/api/...`; `studybuddy.web.WebServer` (JDK built-in HTTP server, no libraries) receives them, calls the same `StudyService` backend and replies with JSON. Custom exceptions are sent back by class name and shown on the page.

The program must run with the project folder as the working directory (NetBeans does this by default), because it reads `config.txt` and the `data/` folder from there.

### Run without an IDE (terminal)
```bash
cd StudyBuddy
mkdir -p out && javac -d out src/main/java/studybuddy/*.java src/main/java/studybuddy/gui/*.java src/main/java/studybuddy/web/*.java
java -cp out studybuddy.Main             # web version at http://localhost:8080
java -cp out studybuddy.Main --swing     # desktop window
java -cp out studybuddy.Main --console   # text menu
```

### AI configuration (`config.txt`)
1. Copy `config.example.txt` to a new file named **`config.txt`** in the same folder.
2. Replace `PASTE_YOUR_API_KEY_HERE` with your API key.
3. `API_URL` and `MODEL` default to Z.AI (GLM). For ILMU or another provider, use the URL and model name from its API documentation. The provider must support the OpenAI-compatible `chat/completions` format.

```
API_KEY=your-real-key
API_URL=https://api.z.ai/api/paas/v4/chat/completions
MODEL=glm-4.5-flash
```

`config.txt` is in `.gitignore`, so the real key is never pushed to GitHub. **Without `config.txt` the program still runs fully**, and the AI features show their fallback messages.

### Sample accounts (created automatically on first run)

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Tutor | `tutor1` | `tutor123` |
| Student | `student1` | `student123` |
| Student | `student2` | `student123` |

To reset to the sample data, delete the `data/` folder and run again.

---

## 4. Data file formats

All files are plain UTF-8 `.txt` files in `data/`, with one record per line and fields separated by `|`. Any `|` typed by a user is replaced with `/` before saving.

| File | Format | Example |
|---|---|---|
| `users.txt` | `role\|username\|passwordHash\|fullName\|extra` (extra = programme for STUDENT, department for TUTOR, `-` for ADMIN) | `STUDENT\|student1\|c4f603c7001f3e16\|Ali Hassan\|Computer Science` |
| `subjects.txt` | `code\|name\|description\|tutorUsername` | `PHY\|Physics\|Forces and motion, ...\|tutor1` |
| `questions.txt` | `id\|subjectCode\|text\|optionA\|optionB\|optionC\|optionD\|answer\|difficulty\|createdBy\|source` (answer A–D; difficulty EASY/MEDIUM/HARD; source MANUAL/AI) | `Q067\|PHY\|What is the SI unit of force?\|joule\|newton\|watt\|pascal\|B\|EASY\|tutor1\|MANUAL` |
| `attempts.txt` | `id\|username\|subjectCode\|score\|total\|dateTime\|wrongQuestionIds` (IDs comma-separated, may be empty) | `A0001\|student1\|PHY\|2\|3\|2026-12-08 14:33\|Q073` |
| `essays.txt` | `id\|subjectCode\|type\|minWords\|maxMarks\|createdBy\|source\|text` (text: new lines stored as `\n`; source MANUAL/AI) | `E013\|BI\|Email\|120\|20\|tutor1\|MANUAL\|You recently went on a school trip...` |
| `essay_submissions.txt` | `id\|username\|promptId\|subjectCode\|dateTime\|wordCount\|score\|maxMarks\|source\|essay\|feedback\|tutorScore\|tutorComment` (source AI/OFFLINE; tutorScore -1 = not marked by a tutor) | `S0001\|student1\|E014\|BI\|2026-12-08 14:40\|72\|10\|20\|OFFLINE\|Firstly, ...\|...` |
| `study_sessions.txt` | `username\|subjectCode\|method\|minutes\|date\|time` (method POMODORO/CUSTOM/FEYNMAN/BLURTING) | `student1\|PHY\|POMODORO\|25\|2026-12-08\|15:06` |
| `review_cards.txt` | `username\|questionId\|box\|dueDate` (Leitner box 1-4, 5 = mastered) | `student1\|Q597\|2\|2026-12-09` |
| `countdowns.txt` | `id\|username\|title\|date` | `C001\|student1\|SPM Bahasa Melayu\|2027-11-03` |
| `goals.txt` | `username\|minutes` (daily study goal; default 120 if not set) | `student1\|90` |
| `studyplans.txt` | `username\|createdAt\|source\|days\|planText` (source AI/OFFLINE; new lines in planText stored as `\n`, backslash as `\\`) | `student1\|2026-12-07 14:33\|AI\|3\|Day 1: ...\nDay 2: ...` |
| `ai_log.txt` | Multi-line blocks: `[dateTime] user=... model=...`, `PROMPT: ...`, `REPLY:` + reply text, then a line of dashes | |
| `config.txt` (project folder) | `KEY=VALUE` lines; `#` starts a comment. Keys: `API_KEY`, `API_URL`, `MODEL` | |

**Reports** are saved in `reports/` as `progress_<username>_<yyyyMMdd_HHmmss>.txt`, `class_<tutor>_<timestamp>.txt` and `system_<timestamp>.txt`.

Passwords are stored as a simple hash (`User.hashPassword`), not plain text. This is for demonstration only and is not production-grade security.

---

## 5. Class design (38 classes)

### Backend – package `studybuddy`

| Class | Purpose |
|---|---|
| `Main` | Entry point: loads data, builds the backend (`createBackend()`), opens the Swing GUI (or the console with `--console`) |
| `StudyService` | Service layer with **every business rule** (login, accounts, subjects, questions, quiz marking, study plans, AI features + offline fallbacks). Used by both GUI and console |
| `DataStore` | Plain arrays (`User[]`, `Subject[]`, `Question[]`, `QuizAttempt[]`, `StudyPlan[]`), each with its own `int` counter; add/search/delete (shifting) with loops; load/save every file |
| `User` *(abstract)* | Common fields, password hashing/validation, `toFileString`, factory `fromFileString`; abstract `getRole`, `showMenu`, `getFeatureList`, `getExtraField` |
| `Student` / `Tutor` / `Admin` | Subclasses that override those methods (polymorphism – the GUI sidebar comes from `getFeatureList()`) |
| `Subject`, `Question`, `QuizAttempt`, `StudyPlan` | Data model classes with file conversion |
| `AIHelper` | The only class that calls the AI: `HttpURLConnection`, JSON built and parsed with `indexOf`/`substring`, logging, throws `AIServiceException` |
| `FileManager` | Read/write/append text files, field cleaning, multi-line encoding, timestamps |
| `ReportGenerator` | Student/class/system reports, leaderboard (bubble sort), recursive progress bar |
| `ConsoleApp`, `InputHelper`, `AppContext`, `QuizEngine` | Scanner text-menu version using the same `StudyService` |

### Frontend – package `studybuddy.gui` (Java Swing)

| Class | Purpose |
|---|---|
| `MainFrame` | Main window; CardLayout switches between login and the dashboard for the user's role |
| `LoginPanel`, `RegisterDialog` | Login (locks for 15 s after 3 failures) and student self-registration |
| `DashboardPanel` *(abstract)* | Sidebar from `user.getFeatureList()`, top bar, page area, `SwingWorker` for AI calls; abstract `buildPages()` |
| `StudentDashboard`, `TutorDashboard`, `AdminDashboard` | Subclasses that build the screens for each role |
| `QuizDialog` | One question at a time, submit, results, "Explain my mistakes (AI)" |
| `Theme`, `Banner`, `FlatButton`, `ArrayTableModel` | Shared styling, coloured message banner, custom buttons, table model backed by `Object[][]` (no Vector/List) |

### Custom exceptions (all extend `StudyBuddyException`)

| Exception | Thrown when | Caught in |
|---|---|---|
| `InvalidInputException` | Empty/invalid field, unanswered quiz question, out-of-range number, corrupt file line | Every form (banner), `QuizDialog`, `InputHelper`, `DataStore` load (skips the line) |
| `AuthenticationException` | Wrong login or wrong current password | `LoginPanel`, Account page, `ConsoleApp` |
| `DuplicateRecordException` | Username or subject code already exists | `RegisterDialog`, Admin Users, Tutor My Subjects |
| `RecordNotFoundException` | User, subject or question not found | Tutor and Admin pages |
| `PermissionDeniedException` | Tutor edits a subject they don't own; admin deletes self / last admin / tutor with subjects | Tutor Question Bank, Admin Users |
| `StorageFullException` | A `DataStore` array is full | Any add form (as `StudyBuddyException`) |
| `AIServiceException` | No API key, no internet, timeout, HTTP error, unreadable reply | AI Tutor, Study Planner, Quiz explain, AI generator → offline fallback |

Errors are shown in the GUI as `ExceptionName: message` so each caught exception is visible.

### Project report and diagrams

`docs/` contains the UML class diagrams, screenshots and the filled-in project report (`Gxx_T1_StudyBuddy_Report.docx`).

### Course topics covered (Week 1–10)

| Topic | Where |
|---|---|
| Fundamentals (variables, types, operators, casting, String formatting) | Everywhere; `printf` tables, `(int) Math.round(...)`, `(char)` casts in `AIHelper` |
| Selection (`if/else if`, `switch`, ternary) | Menus (`switch`), `QuizEngine.getFeedback`, `AIHelper.loadConfig` |
| Loops (`for`, `while`, `do-while`, nested loops, `break`/`continue`) | Searches in `DataStore`, login `do-while`, sorting, file reading |
| Methods (parameters, return values, overloading, static) | `printSubjects()`/`printSubjects(Subject[])`, `chooseSubject` overloads, `Question.display()`/`display(int)`, `FileManager.writeLines` overloads |
| Recursion | `ReportGenerator.progressBar` |
| Arrays (1-D, parallel arrays, searching, sorting, shifting on delete, manual resize) | `DataStore`, leaderboard bubble sort, offline plan selection sort, `FileManager.readLines` |
| Strings (`indexOf`, `substring`, `split`, `charAt`, `replace`, `StringBuilder`) | JSON building/parsing in `AIHelper`, AI question parsing in `StudyService.parseAIQuestion`, file records |
| File I/O | `FileManager`, `DataStore.loadAll/saveAll`, reports, AI log |
| Classes & objects (encapsulation, constructors, getters/setters, `toString`) | All model classes |
| Inheritance, polymorphism, abstract classes, `instanceof`, custom exceptions | `User` and `DashboardPanel` hierarchies, `user.getFeatureList()`, `user.showMenu(ctx)`, 8 custom exceptions under `StudyBuddyException` |

### Business rules
- Usernames must be unique, 3–20 letters/digits/`_`. Passwords must be at least 6 characters.
- After 3 failed logins the GUI login form is locked for 15 seconds (the console version returns to the main menu).
- Tutors can only add or delete questions in subjects they own.
- An admin cannot delete themselves or the last admin, and cannot delete a tutor who still owns subjects (they must reassign them first).
- Deleting a subject also deletes its questions. Quiz history is kept when an account is deleted.
- AI-generated questions are only added after the tutor reviews and accepts each one.
