# CarePoint Demo Explainer

This guide explains the Hospital Management System project in demo-friendly terms. CarePoint runs as one Java program: Java serves the pages, handles API requests, applies the hospital rules, and saves records to local files. The browser UI uses plain HTML, CSS, and JavaScript.

## 1. Project map

```text
Browser page (web/)
      │ fetch() requests
      ▼
WebServerApp.java  ── routes requests on port 8080
      │
      ├── HospitalManager.java ── patient, doctor, appointment rules + storage
      ├── BillingService.java  ── bill calculation + receipt file
      ├── model/               ── Patient, Doctor, Appointment, Bill objects
      └── util/                ── form parsing, responses, JSON formatting
                                  │
                                  ▼
                             data/*.dat
```

## 2. Files, one by one

### Project root

- **`README.md`** — Quick setup and run instructions. It tells you to use `run.bat` on Windows or `run.sh` on macOS/Linux and then open `http://localhost:8080`.
- **`STRUCTURE.md`** — The original architecture specification and implementation constraints. It describes the intended folder layout and the rules for Java, JSON, persistence, validation, and frontend safety.
- **`EXPLAINER.md`** — This demo guide.
- **`.gitignore`** — Excludes generated build output, local record files, invoices, and the temporary Java source list from Git.
- **`run.bat`** — Windows launcher. It gathers the Java source file paths, compiles them into `out/`, and starts `main.WebServerApp`.
- **`run.sh`** — macOS/Linux equivalent of `run.bat`. It uses `find` to collect sources, compiles them with `javac`, and starts the same Java entry point.

### `src/model/` — the data shapes

These classes describe the records that move between the browser and backend. They are serializable so Java can save them in `.dat` files.

- **`Person.java`** — Shared base class for people in the system. It stores ID, name, age, and contact details; `Patient` and `Doctor` inherit those fields.
- **`Patient.java`** — A patient record. It adds ailment/notes, gender, assigned doctor ID, admission state, and work status. New patients start with `PENDING`; completing care changes status to `COMPLETED`. `admitted` is a separate flag from care status.
- **`Doctor.java`** — A doctor record. It adds specialization, consultation fee, and whether the doctor is available for appointments.
- **`Appointment.java`** — A booked visit linking a patient and doctor to a date. Its status starts as `PENDING` and can become `COMPLETED`.
- **`Bill.java`** — A saved bill with patient ID, room days, consultation amount, medicine amount, and a precomputed total.

### `src/service/` — rules and saved data

- **`HospitalManager.java`** — Owns the in-memory patient, doctor, and appointment collections. It validates new records, books appointments, changes statuses, loads records when the server starts, and writes changes to `data/*.dat`. When it loads older Patient or Appointment records with no status field, it normalizes their status to `PENDING` and saves the migrated records.
- **`BillingService.java`** — Loads and saves bills in `data/bills.dat`. When asked to generate a bill, it checks the patient and charge values, saves the bill, and writes a readable receipt under `invoices/`.

### `src/util/` — shared HTTP and JSON helpers

- **`HttpHelper.java`** — Reads UTF-8 request bodies, parses HTML form data, and sends HTTP responses with the correct UTF-8 byte length and content type.
- **`JsonHelper.java`** — Escapes strings safely and formats patients, doctors, appointments, and bills as JSON. This replaces an external JSON library.

### `src/main/`

- **`WebServerApp.java`** — The program entry point and HTTP controller. It starts the built-in `HttpServer` on port `8080`, connects API paths to service methods, converts request values, returns JSON errors, and serves files from `web/`. `/` serves `index.html`; `/doctor` and `/doctor.html` serve the Doctor Queue page. It also rejects static-file paths that escape the `web/` folder.

### `web/` — browser interface

- **`index.html`** — Reception/dashboard page. It provides navigation between Patients, Doctors, Appointments, Billing, a record search, and the area where forms and tables appear.
- **`app.js`** — Dashboard behavior. It fetches records from the API, builds tables using DOM methods, opens the create forms, submits changes, and shows success/error messages. User-entered values are assigned as text, not inserted as HTML.
- **`doctor.html`** — Doctor Queue page. It provides Reception/Doctor Queue navigation, the pending count, and the container for the queue table or empty state.
- **`doctor.js`** — Loads pending patients from the API, renders the queue, and handles “Mark complete.” On success it removes that patient from the visible list, updates the count, and shows a toast without reloading the page.
- **`style.css`** — Shared styles for the sidebar, dashboard, forms, tables, badges, queue count, toast messages, and small-screen layout. Both HTML pages load this file using a relative asset path.

### Runtime folders

These are created by the program or launcher; they are not Java source code.

- **`out/`** — Compiled `.class` files produced by `javac`.
- **`data/patients.dat`** — Serialized patient map.
- **`data/doctors.dat`** — Serialized doctor map.
- **`data/appointments.dat`** — Serialized appointment list.
- **`data/bills.dat`** — Serialized bill map.
- **`invoices/`** — Text receipts produced by billing.

The `.dat` files are Java binary serialization files, so open them through the application rather than a text editor. They persist when the server stops and starts again.

## 3. How a request moves through the app

Example: registering a patient on the Reception page.

1. `index.html` loads `app.js` and `style.css`.
2. `app.js` collects the form fields and sends them to `POST /api/patients`.
3. `WebServerApp` parses the form and constructs a `Patient` object.
4. `HospitalManager.addPatient()` validates its fields and unique ID, then saves the patient map to `data/patients.dat`.
5. The server returns JSON. The page shows a success toast and refreshes the current patient list.

Example: completing a patient in the Doctor Queue.

1. `doctor.js` loads `GET /api/patients/pending` and displays only `PENDING` patients.
2. Clicking “Mark complete” sends `POST /api/patients/complete` with the patient ID.
3. `HospitalManager.completePatient()` changes the patient (and related appointment records) to `COMPLETED` and saves the updated files.
4. The server returns the updated patient as JSON. The page removes the row, reduces the counter, and displays a confirmation toast.

## 4. Useful demo URLs and API calls

- **Reception dashboard:** `http://localhost:8080/`
- **Doctor Queue:** `http://localhost:8080/doctor.html` (short route: `http://localhost:8080/doctor`)
- **All patients:** `GET /api/patients`
- **Pending patients:** `GET /api/patients/pending` or `GET /api/patients?status=PENDING`
- **Create patient:** `POST /api/patients` with form fields `action=create`, `id`, `name`, `age`, `contact`, and optionally `gender` and `ailment`.
- **Complete patient:** `POST /api/patients/complete` with form field `id`.
- **Doctors:** `GET /api/doctors`; create or toggle availability with `POST /api/doctors`.
- **Appointments:** `GET /api/appointments`; book or complete through `POST /api/appointments`.
- **Bills:** `GET /api/bills`; generate with `POST /api/bills` and `patientId`, `roomDays`, and `medicineCost`.

## 5. A short presentation walkthrough

You can describe the design like this:

> “CarePoint uses a built-in Java HTTP server, so it does not need a web framework or external database. The browser sends form requests to Java API routes. Service classes validate and update model objects, and Java serialization saves those objects locally. The Doctor Queue reads pending patients from the same patient store. When a doctor completes a patient, the API updates the saved status, so the change is still there after restarting the server.”

For the live demo, start with `run.bat`, register a patient on Reception, open the Doctor Queue, mark the patient complete, and refresh the page. The patient should no longer be pending. You can also open the Patients tab to see that the record remains in the system with its completed status in the API data.
