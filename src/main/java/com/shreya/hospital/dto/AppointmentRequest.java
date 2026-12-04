package com.shreya.hospital.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AppointmentRequest {

    @NotBlank(message = "Patient name is required")
    @Size(min = 2, max = 120, message = "Patient name must be between 2 and 120 characters")
    private String patientName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9\\s\\-]{10,15}$", message = "Please enter a valid 10-digit mobile number")
    private String phone;

    @Email(message = "Please enter a valid email address")
    @Size(max = 150)
    private String email;

    @Size(max = 60)
    private String genderAge;

    @Size(max = 100)
    private String doctorId; // Doctor slug or "Any Available Specialist"

    @NotBlank(message = "Please select a clinical specialty")
    @Size(max = 80)
    private String specialty; // Specialty slug

    @NotBlank(message = "Please select a consultation date")
    private String date; // YYYY-MM-DD

    @NotBlank(message = "Please select a consultation time slot")
    @Size(max = 80)
    private String timeSlot;

    @Size(max = 500, message = "Notes must be 500 characters or fewer")
    private String notes;

    private boolean consent;

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getGenderAge() { return genderAge; }
    public void setGenderAge(String genderAge) { this.genderAge = genderAge; }
    public String getDoctorId() { return doctorId; }
    public void setDoctorId(String doctorId) { this.doctorId = doctorId; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isConsent() { return consent; }
    public void setConsent(boolean consent) { this.consent = consent; }
}
