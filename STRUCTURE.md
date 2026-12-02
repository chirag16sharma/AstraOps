# Hospital Management System (HMS) — Project Architecture & Agent Instructions

## 1. Project Overview
* **Title:** Hospital Management System (HMS)
* **Domain:** Healthcare
* **Core Constraint:** **100% Pure Standard Java (JDK 11+)** for the backend and **Vanilla HTML5 / CSS3 / ES6+ JavaScript** for the frontend.
* **Zero-Dependency Rule:** Do **NOT** use Spring Boot, Maven/Gradle external dependencies, Jackson/Gson libraries, Tomcat, React, Tailwind CDN, or external SQL databases unless explicitly instructed. Use Java's built-in `com.sun.net.httpserver.HttpServer` for web serving and `java.io.Serializable` for local binary storage.

---

## 2. Directory & File Structure

```text
HospitalManagementSystem/
├── ARCHITECTURE.md                 # This specification & agent ruleset
├── README.md                       # Setup, compilation, and run commands
├── run.sh / run.bat                # One-click compile & start scripts
├── data/                           # Auto-generated persistence storage (gitignored)
│   ├── patients.dat                # Serialized Map<String, Patient>
│   ├── doctors.dat                 # Serialized Map<String, Doctor>
│   ├── appointments.dat            # Serialized List<Appointment>
│   └── bills.dat                   # Serialized Map<String, Bill>
├── invoices/                       # Auto-generated printable .txt receipts
├── out/                            # Compiled .class bytecode output directory
├── src/                            # Java Backend Source Code
│   ├── model/                      # Domain Entities (Serializable POJOs)
│   │   ├── Person.java             # Abstract base class (id, name, age, contact)
│   │   ├── Patient.java            # Extends Person (ailment, admitted, doctorId)
│   │   ├── Doctor.java             # Extends Person (specialization, fee, available)
│   │   ├── Appointment.java        # Links patientId, doctorId, date, status
│   │   └── Bill.java               # Itemized charges & total calculation
│   ├── service/                    # Business Logic, Persistence & JSON Serialization
│   │   ├── HospitalManager.java    # Core CRUD, validation & file I/O coordinator
│   │   └── BillingService.java     # Fee calculation & .txt receipt generator
│   ├── util/                       # Shared Helpers
│   │   ├── JsonHelper.java         # Manual JSON escaping & serialization builders
│   │   └── HttpHelper.java         # URL form/query parsing & HTTP response writers
│   └── main/                       # Application Entry Point & Routing
│       └── WebServerApp.java       # Embedded HttpServer & REST API controller
└── web/                            # Static Frontend Assets
    ├── index.html                  # Single-page tabbed dashboard (Patients, Doctors, Appointments, Billing)
    ├── style.css                   # Responsive CSS variables, grid layout, status badges
    └── app.js                      # Fetch API client, state store, search/filter & DOM renderer
```

---

## 3. End-to-End File & Data Flow Mapping

### 3.1 Backend Layer Mapping (`src/`)

| File Path | Responsibility | Dependencies | Outputs / Side Effects |
| :--- | :--- | :--- | :--- |
| `src/model/Person.java` | Abstract superclass enforcing OOP inheritance and `Serializable` contract. | `java.io.Serializable` | Base fields: `id`, `name`, `age`, `contact`. |
| `src/model/Patient.java` | Represents patient record and admission lifecycle (`admit`/`discharge`). | `model.Person` | `ailment`, `assignedDoctorId`, `admitted` boolean. |
| `src/model/Doctor.java` | Represents medical staff, department specialization, and shift availability. | `model.Person` | `specialization`, `consultationFee`, `available` boolean. |
| `src/model/Appointment.java` | Associates a `Patient` with an available `Doctor` on a specific date. | `java.io.Serializable` | `appointmentId`, `patientId`, `doctorId`, `date`, `status`. |
| `src/model/Bill.java` | Encapsulates consultation, room stay, and medicine charges. | `java.io.Serializable` | `billId`, `patientId`, `roomDays`, `medicineCost`, `totalAmount`. |
| `src/util/JsonHelper.java` | Converts Java models/collections into valid RFC-8259 JSON strings without third-party libraries. | `model.*` | Escapes quotes (`\"`), backslashes (`\\`), and newlines in user strings. |
| `src/util/HttpHelper.java` | Parses `application/x-www-form-urlencoded` payloads and writes UTF-8 HTTP responses. | `com.sun.net.httpserver.*` | Standardizes `200`, `400`, `404`, and `500` JSON responses. |
| `src/service/HospitalManager.java` | Thread-safe in-memory store (`LinkedHashMap`) + disk persistence (`ObjectOutputStream`). | `model.*`, `java.io.*` | Reads/writes `data/*.dat` on startup and every state mutation. |
| `src/service/BillingService.java` | Computes final bill upon discharge and writes formatted text invoice. | `model.Bill`, `model.Patient` | Creates `invoices/Bill_<billId>.txt` and updates `data/bills.dat`. |
| `src/main/WebServerApp.java` | Binds `InetSocketAddress(8080)`, serves static files from `web/`, and routes `/api/*`. | `service.*`, `util.*` | Launches HTTP server on `http://localhost:8080`. |

### 3.2 Frontend-to-Backend API Mapping (`web/` $\leftrightarrow$ `WebServerApp.java`)

| UI Tab / Action (`web/index.html` + `web/app.js`) | HTTP Method & Endpoint | Request Payload / Query | Backend Handler (`WebServerApp` $\rightarrow$ `HospitalManager`) | Response |
| :--- | :--- | :--- | :--- | :--- |
| **Load Patients Tab** | `GET /api/patients` | None | `manager.getAllPatients()` $\rightarrow$ `JsonHelper.patientsToJson()` | `200 OK` JSON Array |
| **Register Patient Form** | `POST /api/patients` | `action=create&id=...&name=...&age=...&contact=...&ailment=...` | `manager.addPatient(Patient)` $\rightarrow$ `saveAll()` | `200 OK` `{"status":"ok"}` |
| **Discharge Button** | `POST /api/patients` | `action=discharge&id=P101` | `manager.dischargePatient(id)` $\rightarrow$ `saveAll()` | `200 OK` `{"status":"ok"}` |
| **Load Doctors Tab** | `GET /api/doctors` | None | `manager.getAllDoctors()` $\rightarrow$ `JsonHelper.doctorsToJson()` | `200 OK` JSON Array |
| **Add Doctor / Toggle Shift** | `POST /api/doctors` | `action=create` or `action=toggle&id=D101` | `manager.addDoctor()` / `manager.toggleDoctorAvailability()` | `200 OK` `{"status":"ok"}` |
| **Book / Complete Appointment** | `GET` / `POST /api/appointments` | `patientId=...&doctorId=...&date=YYYY-MM-DD` | Validates doctor availability & prevents double-booking | `200 OK` or `400 Bad Request` |
| **Generate & View Bills** | `GET` / `POST /api/bills` | `patientId=...&roomDays=3&medicineCost=450` | `billingService.generateBill(...)` $\rightarrow$ writes `.txt` receipt | `200 OK` JSON Bill Object |

---

## 4. Critical Instructions for the AI Coding Agent

When generating, refactoring, or debugging code in this repository, **you MUST strictly obey the following rules**:

### Rule 1: Strict Standard-Library Purity (No External Dependencies)
* **Backend:** Only import packages from `java.*`, `javax.*`, and `com.sun.net.httpserver.*`. Never generate `pom.xml`, `build.gradle`, or imports like `org.springframework.*` or `com.google.gson.*`.
* **Frontend:** Write vanilla HTML5, CSS3, and ES6+ JavaScript. Do not introduce `npm`, `package.json`, React, Vue, or external CDN links (so the app works 100% offline during college lab evaluations).

### Rule 2: Manual JSON Safety & String Escaping
* Because no JSON parser library is used, **all string fields serialized to JSON MUST pass through `JsonHelper.escape(String)`** to escape `"`, `\`, `\n`, and `\r`. Unescaped user input (e.g., an ailment description containing quotes) will break `response.json()` in `app.js`.
* Always set the response header `Content-Type: application/json; charset=UTF-8` and calculate byte length using `response.getBytes(StandardCharsets.UTF_8).length` (never `String.length()`, which fails on multi-byte characters).

### Rule 3: Path Traversal Protection in Static File Server
* In `WebServerApp.java`, when mapping incoming URLs to the `web/` directory, normalize the path (`Path.of("web").resolve(cleanPath).normalize()`) and verify that it starts with `Path.of("web").normalize()`. Reject any `..` traversal attempts with `403 Forbidden`.

### Rule 4: Persistence & Directory Auto-Creation
* Ensure `data/` and `invoices/` directories are automatically created at startup via `new File("data").mkdirs()` and `new File("invoices").mkdirs()` inside `HospitalManager` and `BillingService` constructors.
* Every mutating `POST` operation (`add`, `update`, `discharge`, `delete`) **must immediately flush state to disk** (`saveData()`) so killing the terminal process never loses records.
* Always declare `private static final long serialVersionUID = 1L;` on every `Serializable` model class so minor method additions do not trigger `InvalidClassException` when loading existing `.dat` files.

### Rule 5: Input Validation & Graceful Error Handling
* Never allow `NumberFormatException` or `NullPointerException` to crash an `HttpHandler` thread without sending a response—an unclosed `HttpExchange` causes the browser `fetch()` call to hang indefinitely.
* Wrap every `HttpHandler` body in a top-level `try { ... } catch (Exception e)` block that returns HTTP `400` or `500` with `{"error": "<message>"}` and always calls `exchange.close()` in a `finally` block.
* Enforce domain validations in `HospitalManager`:
  1. Reject duplicate `Patient` or `Doctor` IDs.
  2. Reject `Appointment` bookings if `doctor.isAvailable() == false` or if the doctor already has an active appointment on that `date`.
  3. Reject `Bill` generation if the `patientId` does not exist.

### Rule 6: Frontend UX & DOM Security
* In `web/app.js`, sanitize dynamic text rendered into `innerHTML` (or use `textContent` / DOM element creation) to prevent broken markup when displaying user-entered names or diagnoses.
* Keep all UI state synchronized: after every successful `POST` request, re-fetch the active tab's data and display a non-blocking status banner/toast (success in green, validation errors from the Java API in red).