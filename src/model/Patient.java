package model;

public class Patient extends Person {
    private static final long serialVersionUID = 1L;
    private String ailment;
    private String assignedDoctorId;
    private boolean admitted;

    public Patient(String id, String name, int age, String contact, String ailment) {
        super(id, name, age, contact); this.ailment = ailment; this.admitted = true;
    }
    public String getAilment() { return ailment; }
    public String getAssignedDoctorId() { return assignedDoctorId; }
    public boolean isAdmitted() { return admitted; }
    public void setAilment(String ailment) { this.ailment = ailment; }
    public void setAssignedDoctorId(String id) { this.assignedDoctorId = id; }
    public void admit() { admitted = true; }
    public void discharge() { admitted = false; }
}
