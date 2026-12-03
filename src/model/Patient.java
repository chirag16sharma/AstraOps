package model;

public class Patient extends Person {
    private static final long serialVersionUID = 1L;
    private String ailment;
    private String assignedDoctorId;
    private boolean admitted;
    private String status = "PENDING";
    private String gender;

    public Patient(String id, String name, int age, String contact, String ailment) {
        super(id, name, age, contact); this.ailment = ailment; this.admitted = true;
    }
    public Patient(String id, String name, int age, String contact, String ailment, String gender) {
        this(id, name, age, contact, ailment); this.gender = gender;
    }
    public String getAilment() { return ailment; }
    public String getGender() { return gender == null ? "" : gender; }
    public String getAssignedDoctorId() { return assignedDoctorId; }
    public boolean isAdmitted() { return admitted; }
    public String getStatus() { return status == null ? "PENDING" : status; }
    public boolean normalizeStatus() { if (status == null) { status = "PENDING"; return true; } return false; }
    public void setAilment(String ailment) { this.ailment = ailment; }
    public void setAssignedDoctorId(String id) { this.assignedDoctorId = id; }
    public void setStatus(String status) { this.status = status; }
    public void admit() { admitted = true; }
    public void discharge() { admitted = false; }
}
