package util;

import model.*;
import java.util.*;

public final class JsonHelper {
    private JsonHelper() { }
    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) switch (c) {
            case '"': b.append("\\\""); break; case '\\': b.append("\\\\"); break;
            case '\n': b.append("\\n"); break; case '\r': b.append("\\r"); break;
            case '\t': b.append("\\t"); break; default: if (c < 32) b.append(String.format("\\u%04x", (int)c)); else b.append(c);
        }
        return b.toString();
    }
    private static String q(String s) { return "\"" + escape(s) + "\""; }
    public static String patientsToJson(List<Patient> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Patient p : list) j.add(patientToJson(p));
        return j.toString();
    }
    public static String patientToJson(Patient p) {
        return "{\"id\":"+q(p.getId())+",\"name\":"+q(p.getName())+",\"age\":"+p.getAge()+",\"gender\":"+q(p.getGender())+",\"contact\":"+q(p.getContact())+",\"email\":"+q(p.getEmail())+",\"ailment\":"+q(p.getAilment())+",\"assignedDoctorId\":"+q(p.getAssignedDoctorId())+",\"assignedDoctorName\":"+q(p.getAssignedDoctorName())+",\"assignmentStatus\":"+q(p.getAssignmentStatus())+",\"admitted\":"+p.isAdmitted()+",\"status\":"+q(p.getStatus())+"}";
    }
    public static String doctorsToJson(List<Doctor> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Doctor d : list) j.add("{\"id\":"+q(d.getId())+",\"name\":"+q(d.getName())+",\"age\":"+d.getAge()+",\"contact\":"+q(d.getContact())+",\"specialization\":"+q(d.getSpecialization())+",\"consultationFee\":"+d.getConsultationFee()+",\"available\":"+d.isAvailable()+"}");
        return j.toString();
    }
    public static String appointmentsToJson(List<Appointment> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Appointment a : list) j.add("{\"appointmentId\":"+q(a.getAppointmentId())+",\"patientId\":"+q(a.getPatientId())+",\"doctorId\":"+q(a.getDoctorId())+",\"date\":"+q(a.getDate())+",\"time\":"+q(a.getTime())+",\"status\":"+q(a.getStatus())+"}"); return j.toString();
    }
    public static String billsToJson(List<Bill> list) {
        StringJoiner j = new StringJoiner(",", "[", "]");
        for (Bill b : list) j.add("{\"billId\":"+q(b.getBillId())+",\"patientId\":"+q(b.getPatientId())+",\"roomDays\":"+b.getRoomDays()+",\"consultationFee\":"+b.getConsultationFee()+",\"medicineCost\":"+b.getMedicineCost()+",\"totalAmount\":"+b.getTotalAmount()+"}"); return j.toString();
    }
    public static String status(String s) { return "{\"status\":"+q(s)+"}"; }
    public static String error(String s) { return "{\"error\":"+q(s)+"}"; }
}
