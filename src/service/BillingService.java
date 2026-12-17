package service;

import model.Bill;
import model.Doctor;
import model.Patient;
import java.io.*;
import java.util.*;

public class BillingService {
    private static final Map<String, Bill> bills = new LinkedHashMap<>();
    private final File dataDir = new File("data");
    private final File invoiceDir = new File("invoices");
    public BillingService() { dataDir.mkdirs(); invoiceDir.mkdirs(); load(); }
    @SuppressWarnings("unchecked") private synchronized void load() {
        File f = new File(dataDir, "bills.dat"); if (!f.exists()) return;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) { Object o = in.readObject(); if (o instanceof Map) bills.putAll((Map<String,Bill>)o); }
        catch (IOException | ClassNotFoundException e) { System.err.println("Could not load bills: " + e.getMessage()); }
    }
    private synchronized void save() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(new File(dataDir, "bills.dat")))) { out.writeObject(bills); }
        catch (IOException e) { throw new IllegalStateException("Could not save bills: " + e.getMessage()); }
    }
    public synchronized Bill generateBill(Patient patient, Doctor doctor, double medicineCost, int roomDays) {
        if (patient == null) throw new IllegalArgumentException("Patient not found");
        if (patient.isAdmitted()) throw new IllegalArgumentException("Patient must be discharged before billing");
        if (medicineCost < 0 || !Double.isFinite(medicineCost) || roomDays < 0) throw new IllegalArgumentException("Charges and room days must be non-negative");
        String id = "B" + System.currentTimeMillis();
        double fee = doctor == null ? 0 : doctor.getConsultationFee();
        Bill bill = new Bill(id, patient.getId(), roomDays, fee, medicineCost);
        bills.put(id, bill); save();
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(invoiceDir, "Bill_" + id + ".txt")), "UTF-8"))) {
            out.println("HOSPITAL BILL"); out.println("Bill ID: " + id); out.println("Patient: " + patient.getName() + " (" + patient.getId() + ")");
            out.println("Consultation: " + fee); out.println("Room stay (" + roomDays + " days): " + (roomDays * 1500.0));
            out.println("Medicine: " + medicineCost); out.println("TOTAL: " + bill.getTotalAmount());
        } catch (IOException e) { throw new IllegalStateException("Could not write invoice: " + e.getMessage()); }
        return bill;
    }
    public synchronized static List<Bill> getAllBills() { return new ArrayList<>(bills.values()); }
}
