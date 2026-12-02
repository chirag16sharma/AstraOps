package model;

public class Doctor extends Person {
    private static final long serialVersionUID = 1L;
    private String specialization;
    private double consultationFee;
    private boolean available;

    public Doctor(String id, String name, int age, String contact, String specialization, double consultationFee) {
        super(id, name, age, contact); this.specialization = specialization;
        this.consultationFee = consultationFee; this.available = true;
    }
    public String getSpecialization() { return specialization; }
    public double getConsultationFee() { return consultationFee; }
    public boolean isAvailable() { return available; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }
    public void setConsultationFee(double fee) { this.consultationFee = fee; }
    public void setAvailable(boolean available) { this.available = available; }
    public void toggleAvailability() { available = !available; }
}
