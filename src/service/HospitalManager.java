package service;

import model.*;
import java.io.*;
import java.util.*;

public class HospitalManager {
    private final Map<String, Patient> patients = new LinkedHashMap<>();
    private final Map<String, Doctor> doctors = new LinkedHashMap<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final File dataDir = new File("data");

    public HospitalManager() {
        dataDir.mkdirs(); load("patients.dat", patients); load("doctors.dat", doctors); load("appointments.dat", appointments);
        seedDoctors();
        boolean patientMigration = false;
        for (Patient patient : patients.values()) {
            if (patient.normalizeStatus()) patientMigration = true;
            Doctor doctor = patient.getAssignedDoctorId() == null ? null : doctors.get(patient.getAssignedDoctorId());
            if (patient.normalizeAssignment(doctor == null ? null : doctor.getName())) patientMigration = true;
        }
        if (patientMigration) save("patients.dat", patients);
        boolean appointmentMigration = false;
        for (Appointment appointment : appointments) {
            if (appointment.normalizeStatus()) appointmentMigration = true;
        }
        if (appointmentMigration) save("appointments.dat", appointments);
    }
    private void seedDoctors() {
        if (!doctors.isEmpty()) return;
        doctors.put("D001", new Doctor("D001", "Aarav Mehta", 42, "9000000001", "General Medicine", 500));
        doctors.put("D002", new Doctor("D002", "Nisha Rao", 38, "9000000002", "Internal Medicine", 600));
        doctors.put("D003", new Doctor("D003", "Kabir Shah", 45, "9000000003", "Pediatrics", 550));
        save("doctors.dat", doctors);
    }
    @SuppressWarnings("unchecked") private <T> void load(String file, Object target) {
        File path = new File(dataDir, file); if (!path.exists()) return;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(path))) {
            Object value = in.readObject();
            if (target instanceof Map && value instanceof Map) ((Map<String,T>)target).putAll((Map<String,T>)value);
            else if (target instanceof List && value instanceof List) ((List<T>)target).addAll((List<T>)value);
        } catch (IOException | ClassNotFoundException e) { System.err.println("Could not load " + path + ": " + e.getMessage()); }
    }
    private void save(String file, Object value) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(new File(dataDir, file)))) { out.writeObject(value); }
        catch (IOException e) { throw new IllegalStateException("Could not save " + file + ": " + e.getMessage()); }
    }
    public synchronized List<Patient> getAllPatients() { return new ArrayList<>(patients.values()); }
    public synchronized List<Patient> getPendingPatients() {
        List<Patient> pending = new ArrayList<>();
        for (Patient patient : patients.values()) if ("PENDING".equalsIgnoreCase(patient.getStatus())) pending.add(patient);
        return pending;
    }
    public synchronized List<Doctor> getAllDoctors() { return new ArrayList<>(doctors.values()); }
    public synchronized List<Appointment> getAllAppointments() { return new ArrayList<>(appointments); }
    public synchronized List<Bill> getAllBills() { return BillingService.getAllBills(); }
    public synchronized Patient getPatient(String id) { return patients.get(id); }
    public synchronized Doctor getDoctor(String id) { return doctors.get(id); }
    public synchronized void addPatient(Patient p) {
        validatePerson(p.getId(), p.getName(), p.getAge(), p.getContact());
        if (patients.containsKey(p.getId())) throw new IllegalArgumentException("Patient ID already exists");
        patients.put(p.getId(), p); save("patients.dat", patients);
    }
    public synchronized Patient completePatient(String id) {
        Patient patient = patients.get(id);
        if (patient == null) return null;
        patient.setStatus("COMPLETED");
        for (Appointment appointment : appointments) {
            if (appointment.getPatientId().equals(id)) appointment.setStatus("COMPLETED");
        }
        save("patients.dat", patients);
        save("appointments.dat", appointments);
        return patient;
    }
    public synchronized Patient allotPatient(String patientId, String doctorId) {
        Patient p = patients.get(patientId); Doctor d = doctors.get(doctorId);
        if (p == null) throw new IllegalArgumentException("Patient not found");
        if (d == null) throw new IllegalArgumentException("Doctor not found");
        if (!("UNASSIGNED".equals(p.getAssignmentStatus()) || "PASSED".equals(p.getAssignmentStatus()))) throw new IllegalArgumentException("Patient is not awaiting allotment");
        p.setAssignedDoctorId(d.getId()); p.setAssignedDoctorName(d.getName()); p.setAssignmentStatus("REQUESTED"); save("patients.dat", patients); return p;
    }
    public synchronized Patient respondPatient(String patientId, String doctorId, String action) {
        Patient p = requireOwned(patientId, doctorId);
        if (!"REQUESTED".equals(p.getAssignmentStatus())) throw new IllegalArgumentException("Patient has no pending request for this doctor");
        if ("ACCEPT".equals(action)) { p.setAssignmentStatus("ACCEPTED"); p.setStatus("PENDING"); }
        else if ("PASS".equals(action)) { p.setAssignmentStatus("PASSED"); p.setAssignedDoctorId(null); }
        else throw new IllegalArgumentException("Action must be ACCEPT or PASS");
        save("patients.dat", patients); return p;
    }
    public synchronized Patient completeAssignedPatient(String patientId, String doctorId) {
        Patient p = patients.get(patientId);
        if (p == null) return null;
        if (!"ACCEPTED".equals(p.getAssignmentStatus()) || !Objects.equals(doctorId, p.getAssignedDoctorId())) throw new SecurityException("Only the accepting doctor can complete this patient");
        p.setAssignmentStatus("COMPLETED"); p.setStatus("COMPLETED");
        for (Appointment a : appointments) if (a.getPatientId().equals(patientId)) a.setStatus("COMPLETED");
        save("patients.dat", patients); save("appointments.dat", appointments); return p;
    }
    private Patient requireOwned(String patientId, String doctorId) {
        Patient p = patients.get(patientId);
        if (p == null) throw new IllegalArgumentException("Patient not found");
        if (!Objects.equals(doctorId, p.getAssignedDoctorId())) throw new SecurityException("This patient is assigned to another doctor");
        return p;
    }
    public synchronized void addDoctor(Doctor d) {
        validatePerson(d.getId(), d.getName(), d.getAge(), d.getContact());
        if (d.getConsultationFee() < 0 || !Double.isFinite(d.getConsultationFee())) throw new IllegalArgumentException("Fee must be a valid non-negative amount");
        if (doctors.containsKey(d.getId())) throw new IllegalArgumentException("Doctor ID already exists");
        doctors.put(d.getId(), d); save("doctors.dat", doctors);
    }
    private void validatePerson(String id, String name, int age, String contact) {
        if (blank(id) || blank(name) || blank(contact)) throw new IllegalArgumentException("ID, name, and contact are required");
        if (age < 0 || age > 130) throw new IllegalArgumentException("Age must be between 0 and 130");
    }
    public synchronized void dischargePatient(String id) {
        Patient p = patients.get(id); if (p == null) throw new IllegalArgumentException("Patient not found");
        p.discharge(); save("patients.dat", patients);
    }
    public synchronized void toggleDoctorAvailability(String id) {
        Doctor d = doctors.get(id); if (d == null) throw new IllegalArgumentException("Doctor not found");
        d.toggleAvailability(); save("doctors.dat", doctors);
    }
    public synchronized Appointment bookAppointment(String patientId, String doctorId, String date) {
        Patient p = patients.get(patientId); Doctor d = doctors.get(doctorId);
        if (p == null) throw new IllegalArgumentException("Patient not found");
        if (!p.isAdmitted()) throw new IllegalArgumentException("Patient is discharged");
        if (d == null) throw new IllegalArgumentException("Doctor not found");
        if (!d.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable");
        if (blank(date)) throw new IllegalArgumentException("Appointment date is required");
        for (Appointment a : appointments) if (a.getDoctorId().equals(doctorId) && a.getDate().equals(date) && "Scheduled".equals(a.getStatus())) throw new IllegalArgumentException("Doctor already has an appointment on this date");
        Appointment a = new Appointment("A" + System.currentTimeMillis(), patientId, doctorId, date);
        appointments.add(a); p.setAssignedDoctorId(doctorId); save("appointments.dat", appointments); save("patients.dat", patients); return a;
    }
    public synchronized void completeAppointment(String id) {
        for (Appointment a : appointments) if (a.getAppointmentId().equals(id)) { a.setStatus("COMPLETED"); save("appointments.dat", appointments); return; }
        throw new IllegalArgumentException("Appointment not found");
    }
    public static boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
