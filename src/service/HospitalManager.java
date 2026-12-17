package service;

import model.*;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

public class HospitalManager {
    private final Map<String, Patient> patients = new LinkedHashMap<>();
    private final Map<String, Doctor> doctors = new LinkedHashMap<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final File dataDir = new File("data");

    public HospitalManager() {
        dataDir.mkdirs(); load("patients.dat", patients); load("doctors.dat", doctors); load("appointments.dat", appointments);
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
    public synchronized void registerPatient(Patient p, String doctorId, String appointmentDate) {
        registerPatient(p,doctorId,appointmentDate,"09:00");
    }
    public synchronized void registerPatient(Patient p, String doctorId, String appointmentDate, String appointmentTime) {
        validatePerson(p.getId(), p.getName(), p.getAge(), p.getContact());
        if (patients.containsKey(p.getId())) throw new IllegalArgumentException("Patient ID already exists");
        boolean hasDoctor=!blank(doctorId), hasDate=!blank(appointmentDate);
        if (hasDate && !hasDoctor) throw new IllegalArgumentException("Choose a doctor to schedule an appointment");
        if (!hasDate && !blank(appointmentTime)) throw new IllegalArgumentException("Choose an appointment date for the selected time");
        Doctor doctor=null;
        if (hasDoctor) {
            doctor=doctors.get(doctorId);
            if (doctor==null) throw new IllegalArgumentException("Doctor not found");
            if (!doctor.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable; choose an available doctor");
        }
        Appointment appointment=null;
        if (hasDate) {
            String slot=blank(appointmentTime)?"09:00":appointmentTime;
            validateAppointmentDate(appointmentDate); validateAppointmentTime(slot);
            if (!doctor.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable");
            ensureDoctorSlotAvailable(doctorId,appointmentDate,slot,null);
            appointment=new Appointment("A"+System.currentTimeMillis(),p.getId(),doctorId,appointmentDate,slot);
            p.setAssignedDoctorId(doctorId); p.setAssignedDoctorName(doctor.getName()); p.setAssignmentStatus("ACCEPTED");
        } else if (hasDoctor) {
            p.setAssignedDoctorId(doctorId); p.setAssignedDoctorName(doctor.getName()); p.setAssignmentStatus("REQUESTED");
        }
        patients.put(p.getId(),p);
        if (appointment!=null) appointments.add(appointment);
        save("patients.dat",patients);
        if (appointment!=null) save("appointments.dat",appointments);
    }
    public synchronized Patient completePatient(String id) {
        Patient patient = patients.get(id);
        if (patient == null) return null;
        for (Appointment appointment : appointments) {
            if (appointment.getPatientId().equals(id) && "PENDING".equalsIgnoreCase(appointment.getStatus())) {
                validateAppointmentNotFuture(appointment.getDate());
                appointment.setStatus("COMPLETED");
            }
        }
        boolean open=false;for(Appointment appointment:appointments) if(appointment.getPatientId().equals(id)&&isOpenAppointment(appointment)) open=true;
        if(!open){patient.setStatus("COMPLETED");patient.setAssignmentStatus("COMPLETED");}
        save("patients.dat", patients);
        save("appointments.dat", appointments);
        return patient;
    }
    public synchronized Patient allotPatient(String patientId, String doctorId) {
        Patient p = patients.get(patientId); Doctor d = doctors.get(doctorId);
        if (p == null) throw new IllegalArgumentException("Patient not found");
        if (d == null) throw new IllegalArgumentException("Doctor not found");
        if (!d.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable; choose an available doctor");
        if (!("UNASSIGNED".equals(p.getAssignmentStatus()) || "PASSED".equals(p.getAssignmentStatus()))) throw new IllegalArgumentException("Patient is not awaiting allotment");
        p.setAssignedDoctorId(d.getId()); p.setAssignedDoctorName(d.getName()); p.setAssignmentStatus("REQUESTED"); save("patients.dat", patients); return p;
    }
    public synchronized Patient respondPatient(String patientId, String doctorId, String action) {
        Patient p = requireOwned(patientId, doctorId);
        if (!"REQUESTED".equals(p.getAssignmentStatus())) throw new IllegalArgumentException("Patient has no pending request for this doctor");
        if ("ACCEPT".equals(action)) { Doctor doctor=doctors.get(doctorId); if(doctor==null||!doctor.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable; reception must reassign this patient"); p.setAssignmentStatus("ACCEPTED"); p.setStatus("PENDING"); }
        else if ("PASS".equals(action)) { p.setAssignmentStatus("PASSED"); p.setAssignedDoctorId(null); }
        else throw new IllegalArgumentException("Action must be ACCEPT or PASS");
        save("patients.dat", patients); return p;
    }
    public synchronized Patient completeAssignedPatient(String patientId, String doctorId) {
        return completeAssignedPatient(patientId,doctorId,null);
    }
    public synchronized Patient completeAssignedPatient(String patientId, String doctorId, String appointmentId) {
        Patient p = patients.get(patientId);
        if (p == null) return null;
        boolean appointmentSpecific=!blank(appointmentId);
        if (!appointmentSpecific && (!Arrays.asList("ACCEPTED","COMPLETED").contains(p.getAssignmentStatus()) || !Objects.equals(doctorId, p.getAssignedDoctorId()))) throw new SecurityException("Only the assigned doctor can complete this patient");
        if ("COMPLETED".equals(p.getAssignmentStatus()) && !p.isAdmitted()) throw new IllegalArgumentException("Patient is already discharged");
        if (appointmentSpecific) {
            Appointment selected=findAppointment(appointmentId);
            if (!selected.getPatientId().equals(patientId) || !selected.getDoctorId().equals(doctorId)) throw new SecurityException("Appointment is not assigned to this doctor and patient");
            if (!"PENDING".equalsIgnoreCase(selected.getStatus())) throw new IllegalArgumentException("Appointment is already complete");
            validateAppointmentNotFuture(selected.getDate());
            selected.setStatus("COMPLETED");
        } else {
            boolean hasDueVisit=false;
            for (Appointment a:appointments) if (a.getPatientId().equals(patientId) && a.getDoctorId().equals(doctorId) && "PENDING".equalsIgnoreCase(a.getStatus()) && !isFuture(a.getDate())) hasDueVisit=true;
            boolean hasAppointments=false;
            for (Appointment a:appointments) if (a.getPatientId().equals(patientId) && a.getDoctorId().equals(doctorId) && "PENDING".equalsIgnoreCase(a.getStatus())) hasAppointments=true;
            if(hasAppointments && !hasDueVisit) throw new IllegalArgumentException("Future appointments cannot be completed yet");
            for (Appointment a:appointments) if (a.getPatientId().equals(patientId) && a.getDoctorId().equals(doctorId) && "PENDING".equalsIgnoreCase(a.getStatus()) && !isFuture(a.getDate())) a.setStatus("COMPLETED");
        }
        boolean futureVisit=false;
        for (Appointment a:appointments) if (a.getPatientId().equals(patientId) && isOpenAppointment(a)) futureVisit=true;
        if (!futureVisit) { p.setAssignedDoctorId(doctorId);Doctor doctor=doctors.get(doctorId);if(doctor!=null)p.setAssignedDoctorName(doctor.getName());p.setAssignmentStatus("COMPLETED"); p.setStatus("COMPLETED"); }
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
        if (!"COMPLETED".equals(p.getAssignmentStatus()) && !"COMPLETED".equalsIgnoreCase(p.getStatus())) throw new IllegalArgumentException("Complete the patient's visit before discharge");
        for(Appointment a:appointments) if(a.getPatientId().equals(id) && isOpenAppointment(a)) throw new IllegalArgumentException("Complete or reschedule the patient's open appointments before discharge");
        p.discharge(); save("patients.dat", patients);
    }
    public synchronized void setPatientEmail(String id, String email) {
        Patient p = patients.get(id); if (p == null) throw new IllegalArgumentException("Patient not found");
        p.setEmail(email); save("patients.dat", patients);
    }
    public synchronized void toggleDoctorAvailability(String id) {
        Doctor d = doctors.get(id); if (d == null) throw new IllegalArgumentException("Doctor not found");
        boolean goingOffShift=d.isAvailable(); d.toggleAvailability(); save("doctors.dat", doctors);
        if(goingOffShift) {
            Set<String> affectedPatients=new HashSet<>();
            for(Appointment a:appointments) if(a.getDoctorId().equals(id)&&"PENDING".equalsIgnoreCase(a.getStatus())) { a.setStatus("NEEDS_RESCHEDULE"); affectedPatients.add(a.getPatientId()); }
            for(Patient p:patients.values()) if(id.equals(p.getAssignedDoctorId())&&Arrays.asList("REQUESTED","ACCEPTED").contains(p.getAssignmentStatus())) affectedPatients.add(p.getId());
            for(String patientId:affectedPatients) {
                Patient p=patients.get(patientId);
                if(p!=null && id.equals(p.getAssignedDoctorId()) && Arrays.asList("REQUESTED","ACCEPTED").contains(p.getAssignmentStatus())) {
                    boolean rescheduleNeeded=false;
                    for(Appointment a:appointments) if(a.getPatientId().equals(patientId)&&isOpenAppointment(a)) rescheduleNeeded=true;
                    p.setAssignedDoctorId(null);p.setAssignedDoctorName(null);p.setAssignmentStatus(rescheduleNeeded?"NEEDS_RESCHEDULE":"UNASSIGNED");
                }
            }
            if(!affectedPatients.isEmpty()) { save("appointments.dat",appointments);save("patients.dat",patients); }
        }
    }
    public synchronized Appointment bookAppointment(String patientId, String doctorId, String date) {
        return bookAppointment(patientId,doctorId,date,"09:00");
    }
    public synchronized Appointment bookAppointment(String patientId, String doctorId, String date,String time) {
        Patient p = patients.get(patientId); Doctor d = doctors.get(doctorId);
        if (p == null) throw new IllegalArgumentException("Patient not found");
        if (!p.isAdmitted()) throw new IllegalArgumentException("Patient is discharged");
        if ("NEEDS_RESCHEDULE".equals(p.getAssignmentStatus())) throw new IllegalArgumentException("Use Reschedule to assign this open appointment to a doctor");
        if (Arrays.asList("REQUESTED","ACCEPTED").contains(p.getAssignmentStatus()) && p.getAssignedDoctorId()!=null && !p.getAssignedDoctorId().equals(doctorId)) throw new IllegalArgumentException("Patient already has an active assignment; use Reschedule to change doctors");
        if (d == null) throw new IllegalArgumentException("Doctor not found");
        if (!d.isAvailable()) throw new IllegalArgumentException("Doctor is unavailable");
        if (blank(date)) throw new IllegalArgumentException("Appointment date is required");
        String slot=blank(time)?"09:00":time;
        validateAppointmentDate(date);validateAppointmentTime(slot);
        ensureDoctorSlotAvailable(doctorId,date,slot,null);
        for(Appointment existing:appointments) if(existing.getPatientId().equals(patientId) && existing.getDate().equals(date) && existing.getTime().equals(slot) && "PENDING".equalsIgnoreCase(existing.getStatus())) throw new IllegalArgumentException("Patient already has an appointment at this time");
        Appointment a = new Appointment("A" + System.currentTimeMillis(), patientId, doctorId, date,slot);
        appointments.add(a); p.setAssignedDoctorId(doctorId); p.setAssignedDoctorName(d.getName()); p.setAssignmentStatus("ACCEPTED"); p.setStatus("PENDING"); save("appointments.dat", appointments); save("patients.dat", patients); return a;
    }
    public synchronized Appointment rescheduleAppointment(String appointmentId,String doctorId,String date,String time) {
        Appointment appointment=findAppointment(appointmentId);
        if(!Arrays.asList("PENDING","NEEDS_RESCHEDULE").contains(appointment.getStatus())) throw new IllegalArgumentException("Only an open appointment can be rescheduled");
        Patient patient=patients.get(appointment.getPatientId());
        if(patient==null) throw new IllegalArgumentException("Patient not found");
        if(!patient.isAdmitted()) throw new IllegalArgumentException("A discharged patient cannot be rescheduled");
        Doctor doctor=doctors.get(doctorId);
        if(doctor==null) throw new IllegalArgumentException("Doctor not found");
        if(!doctor.isAvailable()) throw new IllegalArgumentException("Choose an available doctor");
        validateAppointmentDate(date);validateAppointmentTime(time);
        ensureDoctorSlotAvailable(doctorId,date,time,appointmentId);
        for(Appointment existing:appointments) if(!existing.getAppointmentId().equals(appointmentId)&&existing.getPatientId().equals(patient.getId())&&existing.getDate().equals(date)&&existing.getTime().equals(time)&&"PENDING".equalsIgnoreCase(existing.getStatus())) throw new IllegalArgumentException("Patient already has an appointment at this time");
        appointment.reschedule(doctorId,date,time);patient.setAssignedDoctorId(doctorId);patient.setAssignedDoctorName(doctor.getName());patient.setAssignmentStatus("ACCEPTED");patient.setStatus("PENDING");
        save("appointments.dat",appointments);save("patients.dat",patients);return appointment;
    }
    public synchronized void completeAppointment(String id) {
        Appointment a=findAppointment(id);
        if (!"PENDING".equalsIgnoreCase(a.getStatus())) throw new IllegalArgumentException("Appointment is already complete");
        validateAppointmentNotFuture(a.getDate());
        a.setStatus("COMPLETED");
        Patient p=patients.get(a.getPatientId());
        boolean futureVisit=false;
        for(Appointment next:appointments) if(next.getPatientId().equals(a.getPatientId()) && isOpenAppointment(next)) futureVisit=true;
        if(p!=null && !futureVisit) { p.setAssignmentStatus("COMPLETED"); p.setStatus("COMPLETED"); save("patients.dat",patients); }
        save("appointments.dat",appointments);
    }
    private Appointment findAppointment(String id) { for(Appointment a:appointments) if(a.getAppointmentId().equals(id)) return a; throw new IllegalArgumentException("Appointment not found"); }
    private void ensureDoctorSlotAvailable(String doctorId,String date,String time,String excludedId) {
        for(Appointment a:appointments) if(!a.getAppointmentId().equals(excludedId)&&a.getDoctorId().equals(doctorId)&&a.getDate().equals(date)&&a.getTime().equals(time)&&"PENDING".equalsIgnoreCase(a.getStatus())) throw new IllegalArgumentException("Doctor already has an appointment at this time");
    }
    private boolean isOpenAppointment(Appointment appointment) { return Arrays.asList("PENDING","NEEDS_RESCHEDULE").contains(appointment.getStatus()); }
    private void validateAppointmentDate(String date) {
        try { if(LocalDate.parse(date).isBefore(LocalDate.now())) throw new IllegalArgumentException("Appointment date cannot be in the past"); }
        catch(DateTimeParseException e) { throw new IllegalArgumentException("Appointment date must use YYYY-MM-DD"); }
    }
    private void validateAppointmentNotFuture(String date) {
        if(isFuture(date)) throw new IllegalArgumentException("Future appointments cannot be completed yet");
    }
    private boolean isFuture(String date) {
        try { return LocalDate.parse(date).isAfter(LocalDate.now()); }
        catch(DateTimeParseException e) { throw new IllegalArgumentException("Appointment date must use YYYY-MM-DD"); }
    }
    private void validateAppointmentTime(String time) {
        if(time==null||!time.matches("\\d{2}:\\d{2}")) throw new IllegalArgumentException("Appointment time must use HH:MM");
        LocalTime slot;
        try { slot=LocalTime.parse(time); }
        catch(RuntimeException e) { throw new IllegalArgumentException("Appointment time must use HH:MM"); }
        if(slot.getMinute()%30!=0) throw new IllegalArgumentException("Appointment times use 30-minute slots");
    }
    public static boolean blank(String value) { return value == null || value.trim().isEmpty(); }
}
