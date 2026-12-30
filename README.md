# Patient Scheduling and Queue Management System

Console-based Java application for a small clinic. Patients book 30-minute appointments with doctors; staff manage schedules, check-in, and live queues.

**Student:** Hassan Mocksidul  
**Student ID:** M25W7520  
**Course final project**

---

## Features

### Implemented
- **User accounts** – Multi-staff and multi-patient login / logout with role-based menus
- **Doctors’ schedules** – Staff add/modify doctors and 30-minute slots; patients search by name or specialty and view availability
- **Appointments** – Create, modify (reschedule), and cancel; overlap and duplicate checks
- **Patient queue** – Staff check-in, call next, complete, or mark no-show; patients see queue position
- **Data persistence** – CSV files (`users.csv`, `doctors.csv`, `appointments.csv`)

### Not implemented (by design)
- GUI / Swing  
- Database  
- Website / online payment  
- Prescriptions, medical records, emergency cases  
- Email / SMS notifications  

---

## Technologies & Approach

| Area | Choice |
|------|--------|
| Language | Core Java 11+ (tested on Java 21) |
| Input | `Scanner` menus |
| Dates/Times | `java.time` (`LocalDate`, `LocalTime`) |
| Collections | `HashMap` (users, doctors), `ArrayList` (appointments), `ArrayDeque` (queues) |
| File I/O | `java.nio.file` CSV read/write |
| Validation | Regular expressions |
| Errors | try/catch, graceful recovery from bad CSV lines |
| Security | Salted SHA-256 password hashing |

### Class structure (10 cooperating classes)

```
ConsoleApp                  – entry point & menus
model.User                  – base user
model.Staff                 – extends User
model.Patient               – extends User
model.Doctor
model.Appointment
service.AuthenticationService
service.AppointmentService
service.QueueService
service.CsvStore
util.PasswordUtil
util.InputValidator
```

Staff and Patient are subclasses of User (inheritance + polymorphism).  
Services handle authentication, booking, and queue logic.

### Course topics covered
Methods, loops & conditionals, encapsulation, inheritance, polymorphism, collections & iterators, wrapper classes, file I/O, regular expressions, exception handling.

---

## How to run (IntelliJ IDEA)

1. **Open the project**  
   File → Open → select the `PatientSchedulingSystem` folder.

2. **Mark sources** (if needed)  
   Right-click `src/main/java` → Mark Directory as → Sources Root.

3. **Run**  
   Open `ConsoleApp.java` → green arrow next to `main` → Run.  
   Or: Run → Edit Configurations → Application → Main class: `ConsoleApp`  
   Working directory should be the project root so the `data/` folder is created next to it.

4. **First run**  
   Default seed accounts are created automatically:

   | Role    | Username | Password  |
   |---------|----------|-----------|
   | Staff   | admin    | admin123  |
   | Staff   | nurse1   | nurse123  |
   | Patient | john     | pass1234  |
   | Patient | mary     | pass1234  |

   Data files appear under `data/`.

### Command-line compile & run

```bash
cd PatientSchedulingSystem
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
cd out
java ConsoleApp
```

(Run from the `out` directory, or set the working directory to the project root so `data/` is found. Alternatively run from project root after compiling with the classpath including `out`.)

Recommended:

```bash
cd PatientSchedulingSystem
mkdir -p out data
javac -d out $(find src/main/java -name "*.java")
java -cp out ConsoleApp
```

---

## GitHub

```bash
cd PatientSchedulingSystem
git init
git add .
git commit -m "Initial commit: Patient Scheduling and Queue Management System"
git branch -M main
git remote add origin https://github.com/<your-username>/<repo-name>.git
git push -u origin main
```

A `.gitignore` is included (ignores `out/`, `data/*.csv`, IDE files, etc.). You may want to commit empty `data/.gitkeep` if you prefer the folder to exist in the repo without sample data.

---

## Potential implementation notes

- Overlapping appointments for the same doctor are prevented both when listing free slots and at booking time.
- Cancelling or no-show removes the patient from the live queue and keeps queue order correct.
- Invalid dates, menu choices, and corrupted CSV lines are handled so the program does not crash.
- Queues are rebuilt from today’s CHECKED_IN / IN_PROGRESS appointments on startup.

---

## License

Academic / course project use.
