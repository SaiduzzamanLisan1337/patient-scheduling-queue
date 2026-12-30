package service;

import model.Appointment;
import model.Doctor;
import model.User;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages doctor schedules and appointment booking / cancellation.
 * Prevents overlapping appointments for the same doctor.
 */
public class AppointmentService {

    private final List<Appointment> appointments;
    private final Map<String, Doctor> doctors;
    private final CsvStore store;
    private int nextApptId = 1;

    public AppointmentService(List<Appointment> appointments,
                              Map<String, Doctor> doctors,
                              CsvStore store) {
        this.appointments = appointments;
        this.doctors = doctors;
        this.store = store;
        // Compute next id
        for (Appointment a : appointments) {
            try {
                int num = Integer.parseInt(a.getId().replaceAll("[^0-9]", ""));
                if (num >= nextApptId) nextApptId = num + 1;
            } catch (NumberFormatException ignored) {
            }
        }
    }

    public Map<String, Doctor> getDoctors() {
        return doctors;
    }

    public List<Appointment> getAppointments() {
        return appointments;
    }

    public Doctor findDoctorById(String id) {
        return doctors.get(id);
    }

    public List<Doctor> findDoctorsBySpecialty(String specialty) {
        List<Doctor> result = new ArrayList<>();
        String lower = specialty.toLowerCase();
        for (Doctor d : doctors.values()) {
            if (d.getSpecialty().toLowerCase().contains(lower)) {
                result.add(d);
            }
        }
        return result;
    }

    public List<Doctor> getAllDoctors() {
        return new ArrayList<>(doctors.values());
    }

    /**
     * Generate available 30-min slots for a doctor on a given date.
     */
    public List<LocalTime> getAvailableSlots(String doctorId, LocalDate date) {
        Doctor doctor = doctors.get(doctorId);
        if (doctor == null) return Collections.emptyList();

        DayOfWeek dow = date.getDayOfWeek();
        String dayCode = dow.name().substring(0, 3); // MON, TUE, ...
        if (!doctor.getAvailableDays().contains(dayCode)) {
            return Collections.emptyList();
        }

        List<LocalTime> slots = new ArrayList<>();
        LocalTime t = doctor.getWorkStart();
        while (t.plusMinutes(30).compareTo(doctor.getWorkEnd()) <= 0) {
            slots.add(t);
            t = t.plusMinutes(30);
        }

        // Remove already booked (non-cancelled) slots
        for (Appointment a : appointments) {
            if (a.getDoctorId().equals(doctorId)
                    && a.getDate().equals(date)
                    && a.getStatus() != Appointment.Status.CANCELLED
                    && a.getStatus() != Appointment.Status.NO_SHOW) {
                slots.remove(a.getStartTime());
            }
        }
        return slots;
    }

    /**
     * Book a new appointment. Returns error message or null on success.
     */
    public String bookAppointment(String patientUsername, String doctorId,
                                  LocalDate date, LocalTime startTime) {
        Doctor doctor = doctors.get(doctorId);
        if (doctor == null) {
            return "Doctor not found.";
        }
        if (date.isBefore(LocalDate.now())) {
            return "Cannot book appointments in the past.";
        }

        List<LocalTime> available = getAvailableSlots(doctorId, date);
        if (!available.contains(startTime)) {
            return "Selected time slot is not available.";
        }

        // Extra safety: check overlap
        for (Appointment a : appointments) {
            if (a.getDoctorId().equals(doctorId)
                    && a.getStatus() != Appointment.Status.CANCELLED
                    && a.getStatus() != Appointment.Status.NO_SHOW
                    && a.overlaps(date, startTime)) {
                return "Slot overlaps with an existing appointment.";
            }
        }

        // Patient cannot have two appointments at the same time
        for (Appointment a : appointments) {
            if (a.getPatientUsername().equals(patientUsername)
                    && a.getStatus() != Appointment.Status.CANCELLED
                    && a.getStatus() != Appointment.Status.NO_SHOW
                    && a.overlaps(date, startTime)) {
                return "You already have an appointment at this time.";
            }
        }

        String id = "A" + String.format("%04d", nextApptId++);
        Appointment appt = new Appointment(id, patientUsername, doctorId, date, startTime,
                Appointment.Status.BOOKED);
        appointments.add(appt);
        store.saveAppointments(appointments);
        return null;
    }

    public String cancelAppointment(String appointmentId, String requesterUsername, boolean isStaff) {
        Appointment appt = findById(appointmentId);
        if (appt == null) {
            return "Appointment not found.";
        }
        if (!isStaff && !appt.getPatientUsername().equals(requesterUsername)) {
            return "You can only cancel your own appointments.";
        }
        if (appt.getStatus() == Appointment.Status.COMPLETED
                || appt.getStatus() == Appointment.Status.CANCELLED) {
            return "Cannot cancel an appointment that is already " + appt.getStatus();
        }
        appt.setStatus(Appointment.Status.CANCELLED);
        store.saveAppointments(appointments);
        return null;
    }

    public String rescheduleAppointment(String appointmentId, String patientUsername,
                                        LocalDate newDate, LocalTime newTime) {
        Appointment appt = findById(appointmentId);
        if (appt == null) {
            return "Appointment not found.";
        }
        if (!appt.getPatientUsername().equals(patientUsername)) {
            return "You can only reschedule your own appointments.";
        }
        if (appt.getStatus() != Appointment.Status.BOOKED
                && appt.getStatus() != Appointment.Status.CHECKED_IN) {
            return "Only booked or checked-in appointments can be rescheduled.";
        }

        // Temporarily treat as cancelled for availability check
        Appointment.Status oldStatus = appt.getStatus();
        appt.setStatus(Appointment.Status.CANCELLED);

        String error = bookAppointment(patientUsername, appt.getDoctorId(), newDate, newTime);
        if (error != null) {
            appt.setStatus(oldStatus); // restore
            return error;
        }

        // Cancel the old one (already marked cancelled) and keep the new one
        store.saveAppointments(appointments);
        return null;
    }

    public Appointment findById(String id) {
        for (Appointment a : appointments) {
            if (a.getId().equals(id)) return a;
        }
        return null;
    }

    public List<Appointment> getAppointmentsForPatient(String username) {
        return appointments.stream()
                .filter(a -> a.getPatientUsername().equals(username))
                .sorted(Comparator.comparing(Appointment::getDate)
                        .thenComparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public List<Appointment> getAppointmentsForDoctorOnDate(String doctorId, LocalDate date) {
        return appointments.stream()
                .filter(a -> a.getDoctorId().equals(doctorId) && a.getDate().equals(date))
                .filter(a -> a.getStatus() != Appointment.Status.CANCELLED)
                .sorted(Comparator.comparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public void addDoctor(Doctor doctor) {
        doctors.put(doctor.getId(), doctor);
        store.saveDoctors(doctors);
    }

    public void updateDoctor(Doctor doctor) {
        doctors.put(doctor.getId(), doctor);
        store.saveDoctors(doctors);
    }
}
