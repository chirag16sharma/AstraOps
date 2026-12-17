package model;

public class Patient extends Person {
    private static final long serialVersionUID = 1L;
    private String ailment;
    private String assignedDoctorId;
    private String assignedDoctorName;
    private String assignmentStatus = "UNASSIGNED";
    private boolean admitted;
    private String status = "PENDING";
    private String gender;
    private String email;

    public Patient(String id, String name, int age, String contact, String ailment) {
        super(id, name, age, contact); this.ailment = ailment; this.admitted = true;
    }
    public Patient(String id, String name, int age, String contact, String ailment, String gender) {
        this(id, name, age, contact, ailment); this.gender = gender;
    }
    public String getAilment() { return ailment; }
    public String getGender() { return gender == null ? "" : gender; }
    public String getEmail() { return email == null ? "" : email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim(); }
    public String getAssignedDoctorId() { return assignedDoctorId; }
    public String getAssignedDoctorName() { return assignedDoctorName; }
    public String getAssignmentStatus() { return assignmentStatus == null ? "UNASSIGNED" : assignmentStatus; }
    public boolean isAdmitted() { return admitted; }
    public String getStatus() { return status == null ? "PENDING" : status; }
    public boolean normalizeStatus() { if (status == null) { status = "PENDING"; return true; } return false; }
    public boolean normalizeAssignment(String doctorName) {
        boolean changed = false;
        if (assignmentStatus == null) {
            assignmentStatus = "UNASSIGNED";
            if (assignedDoctorId != null) { assignmentStatus = "REQUESTED"; assignedDoctorName = doctorName; }
            changed = true;
        }
        if ("PENDING".equalsIgnoreCase(assignmentStatus)) { assignmentStatus = assignedDoctorId == null ? "UNASSIGNED" : "REQUESTED"; changed = true; }
        if ("COMPLETED".equalsIgnoreCase(getStatus()) && !"COMPLETED".equals(assignmentStatus)) { assignmentStatus = "COMPLETED"; changed = true; }
        if (assignedDoctorName == null && assignedDoctorId != null && doctorName != null) { assignedDoctorName = doctorName; changed = true; }
        return changed;
    }
    public void setAilment(String ailment) { this.ailment = ailment; }
    public void setAssignedDoctorId(String id) { this.assignedDoctorId = id; }
    public void setAssignedDoctorName(String name) { this.assignedDoctorName = name; }
    public void setAssignmentStatus(String status) { this.assignmentStatus = status; }
    public void setStatus(String status) { this.status = status; }
    public void admit() { admitted = true; }
    public void discharge() { admitted = false; }
}
