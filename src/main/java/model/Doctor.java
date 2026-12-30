package model;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a doctor with specialty and working hours.
 * Schedule slots are 30 minutes.
 */
public class Doctor {
    private String id;
    private String name;
    private String specialty;
    private LocalTime workStart; // e.g. 09:00
    private LocalTime workEnd;   // e.g. 17:00
    private List<String> availableDays; // MON, TUE, ... 

    public Doctor() {
        this.availableDays = new ArrayList<>();
    }

    public Doctor(String id, String name, String specialty,
                  LocalTime workStart, LocalTime workEnd, List<String> availableDays) {
        this.id = id;
        this.name = name;
        this.specialty = specialty;
        this.workStart = workStart;
        this.workEnd = workEnd;
        this.availableDays = availableDays != null ? new ArrayList<>(availableDays) : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public LocalTime getWorkStart() {
        return workStart;
    }

    public void setWorkStart(LocalTime workStart) {
        this.workStart = workStart;
    }

    public LocalTime getWorkEnd() {
        return workEnd;
    }

    public void setWorkEnd(LocalTime workEnd) {
        this.workEnd = workEnd;
    }

    public List<String> getAvailableDays() {
        return availableDays;
    }

    public void setAvailableDays(List<String> availableDays) {
        this.availableDays = availableDays;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Doctor doctor = (Doctor) o;
        return Objects.equals(id, doctor.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " - Dr. " + name + " (" + specialty + ") "
                + workStart + "-" + workEnd + " " + availableDays;
    }
}
