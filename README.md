# AstraOps — Hospital Management System

Minor project (Java). Dependency-free hospital dashboard: patients, doctors, appointments, billing. Backend 100% pure Java (JDK 11+, built-in `HttpServer`). Frontend vanilla HTML/CSS/JS. No frameworks, no Maven/Gradle, no external libs, no DB — storage via Java serialization (`.dat` files).

## Features

- **Reception dashboard** — register/manage patients, doctors, appointments, billing, search.
- **Doctor Queue** — view pending patients, mark complete (no page reload).
- **Billing** — generate bills (room days + consultation + medicine cost), auto-written `.txt` receipts.
- **Persistence** — in-memory data flushed to `data/*.dat` on every change; survives restarts.

## Tech stack

| Layer | Tech |
|---|---|
| Backend | Java 11+, `com.sun.net.httpserver.HttpServer` |
| Storage | `java.io.Serializable` → `data/*.dat` |
| Frontend | Vanilla HTML5, CSS3, ES6+ JS (`fetch`, DOM) |
| JSON | Hand-written (`JsonHelper.java`) — no Jackson/Gson |

## Project structure

```
src/
├── main/WebServerApp.java     # HTTP server + routing (entry point)
├── model/                     # Person, Patient, Doctor, Appointment, Bill
├── service/
│   ├── HospitalManager.java   # CRUD, validation, patient/doctor/appointment persistence
│   └── BillingService.java    # Bill calculation + receipt generation
└── util/
    ├── HttpHelper.java        # Request parsing, response writing
    └── JsonHelper.java        # Manual JSON serialization

web/
├── index.html / app.js        # Reception dashboard
├── doctor.html / doctor.js    # Doctor Queue
└── style.css
```

See [`EXPLAINER.md`](EXPLAINER.md) for a file-by-file walkthrough and [`STRUCTURE.md`](STRUCTURE.md) for the architecture spec.

## Getting started

**Requirement:** JDK 11+

```bash
git clone https://github.com/chirag16sharma/AstraOps.git
cd AstraOps
```

Run:
- **Windows:** `run.bat`
- **macOS/Linux:** `./run.sh`

This compiles everything straight with `javac` (no build tool) and starts the server. Open **http://localhost:8080**.

Stop with `Ctrl+C`. Patient/doctor/appointment/bill records live in `data/`; generated receipts live in `invoices/` — both are created automatically and gitignored.

## API reference

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/patients` | List all patients (`?status=PENDING` to filter) |
| `GET` | `/api/patients/pending` | List pending patients only |
| `POST` | `/api/patients` | Create patient (`action=create`, `id`, `name`, `age`, `contact`, `gender`, `ailment`) |
| `POST` | `/api/patients/complete` | Mark a patient `COMPLETED` (`id`) |
| `GET` | `/api/doctors` | List doctors |
| `POST` | `/api/doctors` | Create doctor / toggle availability |
| `GET` | `/api/appointments` | List appointments |
| `POST` | `/api/appointments` | Book or complete an appointment |
| `GET` | `/api/bills` | List bills |
| `POST` | `/api/bills` | Generate bill (`patientId`, `roomDays`, `medicineCost`) |

Pages: `/` (Reception), `/doctor` or `/doctor.html` (Doctor Queue).

## Notes

- Zero-dependency by design — good fit as an academic/minor project demo since nothing needs to be downloaded beyond the JDK.
- New patients start `PENDING`; `admitted` is tracked separately from care status.
- All user input is rendered as text (not HTML) on the frontend, and static file paths are checked against directory traversal.

## License

Not specified — add a license file if you plan to share or submit this publicly.
