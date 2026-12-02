package model;

import java.io.Serializable;

public class Bill implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String billId, patientId;
    private final int roomDays;
    private final double consultationFee, medicineCost, totalAmount;
    public Bill(String billId, String patientId, int roomDays, double consultationFee, double medicineCost) {
        this.billId = billId; this.patientId = patientId; this.roomDays = roomDays;
        this.consultationFee = consultationFee; this.medicineCost = medicineCost;
        this.totalAmount = consultationFee + roomDays * 1500.0 + medicineCost;
    }
    public String getBillId() { return billId; }
    public String getPatientId() { return patientId; }
    public int getRoomDays() { return roomDays; }
    public double getConsultationFee() { return consultationFee; }
    public double getMedicineCost() { return medicineCost; }
    public double getTotalAmount() { return totalAmount; }
}
