package model;

import java.io.Serializable;

public class Appointment implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String appointmentId, patientId, doctorId, date;
    private String status;
    public Appointment(String appointmentId, String patientId, String doctorId, String date) {
        this.appointmentId = appointmentId; this.patientId = patientId; this.doctorId = doctorId;
        this.date = date; this.status = "PENDING";
    }
    public String getAppointmentId() { return appointmentId; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getDate() { return date; }
    public String getStatus() { return status; }
    public boolean normalizeStatus() { if (status == null || "Scheduled".equalsIgnoreCase(status)) { status = "PENDING"; return true; } return false; }
    public void setStatus(String status) { this.status = status; }
}
