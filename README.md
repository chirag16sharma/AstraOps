# Hospital Management System

A dependency-free hospital dashboard built with standard Java 11+ and vanilla HTML, CSS, and JavaScript.

## Run

Install a JDK 11 or newer, then run:

- Windows: `run.bat`
- macOS/Linux: `./run.sh`

Open [http://localhost:8080](http://localhost:8080). Stop the server with Ctrl+C. Records are stored in `data/`; generated receipts are in `invoices/`.

The server compiles directly with `javac`; no build tool or downloaded dependencies are required.

## Intake and appointments

Patient intake can register a walk-in, send an assignment request to an available doctor, or create an appointment by selecting a doctor, date, and 30-minute time slot. Past dates and occupied doctor slots are rejected. Appointments can be rescheduled or reassigned from the Appointments table. Taking a doctor off shift moves their open appointments to **Needs reschedule** and releases affected patients from that doctor's queue. Doctors complete visits in the Doctor Queue; discharge remains a separate confirmed action and is blocked until no open visits remain.

## Emailing bills

Patient registration requires an email address. To email generated bills, configure these environment variables before starting the server:

- `MAIL_HOST` — SMTP server hostname
- `MAIL_PORT` — `465` for implicit TLS or `587` for STARTTLS (defaults to `587` if omitted)
- `MAIL_USER` and `MAIL_PASSWORD` — SMTP credentials
- `MAIL_FROM` — verified sender email address

If SMTP is not configured or delivery fails, the bill and local invoice are still generated, and the Billing screen reports that the email was not sent. Existing patients without an email can have one added in the Email column of the Patients table.

### Configure SMTP on Windows

Use SMTP details from the email provider or organization that will send the bills. `MAIL_HOST` is that provider's SMTP server (for example, `smtp.gmail.com` for Gmail); `MAIL_USER` is the sending account; `MAIL_PASSWORD` is its SMTP password or app password; and `MAIL_FROM` is the verified sender address, usually the same as `MAIL_USER`. Do not use an email account's normal password if the provider requires an app password.

In PowerShell, set the values in the same window before launching the app:

```powershell
$env:MAIL_HOST = 'smtp.gmail.com'
$env:MAIL_PORT = '587'
$env:MAIL_USER = 'billing@example.com'
$env:MAIL_PASSWORD = 'your-app-password'
$env:MAIL_FROM = 'billing@example.com'
.\run.bat
```

Replace the sample host, account, and password with the provider's real SMTP settings. Keep the password private and do not commit it into the project. Environment variables set this way apply only to that PowerShell window; use `587` with STARTTLS or `465` with implicit TLS, then restart the server after changing them.
