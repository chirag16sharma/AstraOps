package model;

import java.io.Serializable;

public class Appointment implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String appointmentId, patientId;
    private String doctorId, date, time;
    private String status;
    public Appointment(String appointmentId, String patientId, String doctorId, String date) {
        this(appointmentId,patientId,doctorId,date,"09:00");
    }
    public Appointment(String appointmentId, String patientId, String doctorId, String date, String time) {
        this.appointmentId = appointmentId; this.patientId = patientId; this.doctorId = doctorId;
        this.date = date; this.time=time; this.status = "PENDING";
    }
    public String getAppointmentId() { return appointmentId; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getDate() { return date; }
    public String getTime() { return time==null||time.isEmpty()?"09:00":time; }
    public String getStatus() { return status; }
    public boolean normalizeStatus() { if (status == null || "Scheduled".equalsIgnoreCase(status)) { status = "PENDING"; return true; } return false; }
    public void setStatus(String status) { this.status = status; }
    public void reschedule(String doctorId,String date,String time) { this.doctorId=doctorId;this.date=date;this.time=time;this.status="PENDING"; }
}
