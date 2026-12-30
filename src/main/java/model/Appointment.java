package model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Represents a booked appointment (30-minute slot).
 */
public class Appointment {
    public enum Status {
        BOOKED, CHECKED_IN, IN_PROGRESS, COMPLETED, CANCELLED, NO_SHOW
    }

    private String id;
    private String patientUsername;
    private String doctorId;
    private LocalDate date;
    private LocalTime startTime;
    private Status status;

    public Appointment() {
        this.status = Status.BOOKED;
    }

    public Appointment(String id, String patientUsername, String doctorId,
                       LocalDate date, LocalTime startTime, Status status) {
        this.id = id;
        this.patientUsername = patientUsername;
        this.doctorId = doctorId;
        this.date = date;
        this.startTime = startTime;
        this.status = status != null ? status : Status.BOOKED;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientUsername() {
        return patientUsername;
    }

    public void setPatientUsername(String patientUsername) {
        this.patientUsername = patientUsername;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return startTime != null ? startTime.plusMinutes(30) : null;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public boolean overlaps(LocalDate otherDate, LocalTime otherStart) {
        if (date == null || otherDate == null || startTime == null || otherStart == null) {
            return false;
        }
        if (!date.equals(otherDate)) {
            return false;
        }
        LocalTime otherEnd = otherStart.plusMinutes(30);
        LocalTime thisEnd = getEndTime();
        // Overlap if start < otherEnd && otherStart < thisEnd
        return startTime.isBefore(otherEnd) && otherStart.isBefore(thisEnd);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Appointment that = (Appointment) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " | " + date + " " + startTime + "-" + getEndTime()
                + " | Dr:" + doctorId + " | Patient:" + patientUsername
                + " | " + status;
    }
}
