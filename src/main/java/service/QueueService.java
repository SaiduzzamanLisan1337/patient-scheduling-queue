package service;

import model.Appointment;

import java.time.LocalDate;
import java.util.*;

/**
 * Manages the live patient queue per doctor using ArrayDeque.
 * Staff check-in patients, call next, complete or cancel.
 */
public class QueueService {

    // doctorId -> queue of appointment ids (checked-in patients waiting)
    private final Map<String, ArrayDeque<String>> queues;
    private final AppointmentService appointmentService;
    private final CsvStore store;

    public QueueService(AppointmentService appointmentService, CsvStore store) {
        this.appointmentService = appointmentService;
        this.store = store;
        this.queues = new HashMap<>();
        // Rebuild queues from any CHECKED_IN / IN_PROGRESS appointments for today
        rebuildQueuesFromAppointments();
    }

    private void rebuildQueuesFromAppointments() {
        LocalDate today = LocalDate.now();
        for (Appointment a : appointmentService.getAppointments()) {
            if (!a.getDate().equals(today)) continue;
            if (a.getStatus() == Appointment.Status.CHECKED_IN
                    || a.getStatus() == Appointment.Status.IN_PROGRESS) {
                queues.computeIfAbsent(a.getDoctorId(), k -> new ArrayDeque<>())
                        .addLast(a.getId());
            }
        }
    }

    /**
     * Check a patient in (they must have a BOOKED appointment for today).
     */
    public String checkIn(String appointmentId) {
        Appointment appt = appointmentService.findById(appointmentId);
        if (appt == null) {
            return "Appointment not found.";
        }
        if (!appt.getDate().equals(LocalDate.now())) {
            return "Can only check in appointments scheduled for today.";
        }
        if (appt.getStatus() != Appointment.Status.BOOKED) {
            return "Appointment is not in BOOKED status (current: " + appt.getStatus() + ").";
        }
        appt.setStatus(Appointment.Status.CHECKED_IN);
        queues.computeIfAbsent(appt.getDoctorId(), k -> new ArrayDeque<>())
                .addLast(appt.getId());
        store.saveAppointments(appointmentService.getAppointments());
        return null;
    }

    /**
     * Call the next patient for a doctor (moves to IN_PROGRESS).
     * Returns the appointment or null if queue empty.
     */
    public Appointment callNext(String doctorId) {
        ArrayDeque<String> q = queues.get(doctorId);
        if (q == null || q.isEmpty()) {
            return null;
        }
        String apptId = q.pollFirst();
        Appointment appt = appointmentService.findById(apptId);
        if (appt != null) {
            appt.setStatus(Appointment.Status.IN_PROGRESS);
            store.saveAppointments(appointmentService.getAppointments());
        }
        return appt;
    }

    public String completeAppointment(String appointmentId) {
        Appointment appt = appointmentService.findById(appointmentId);
        if (appt == null) {
            return "Appointment not found.";
        }
        if (appt.getStatus() != Appointment.Status.IN_PROGRESS
                && appt.getStatus() != Appointment.Status.CHECKED_IN) {
            return "Only in-progress or checked-in appointments can be completed.";
        }
        appt.setStatus(Appointment.Status.COMPLETED);
        // Remove from queue if still present
        ArrayDeque<String> q = queues.get(appt.getDoctorId());
        if (q != null) {
            q.remove(appointmentId);
        }
        store.saveAppointments(appointmentService.getAppointments());
        return null;
    }

    public String markNoShowOrCancelFromQueue(String appointmentId, boolean noShow) {
        Appointment appt = appointmentService.findById(appointmentId);
        if (appt == null) {
            return "Appointment not found.";
        }
        appt.setStatus(noShow ? Appointment.Status.NO_SHOW : Appointment.Status.CANCELLED);
        ArrayDeque<String> q = queues.get(appt.getDoctorId());
        if (q != null) {
            q.remove(appointmentId);
        }
        store.saveAppointments(appointmentService.getAppointments());
        return null;
    }

    /**
     * Position of a patient in a doctor's queue (1-based). Returns -1 if not in queue.
     */
    public int getQueuePosition(String doctorId, String appointmentId) {
        ArrayDeque<String> q = queues.get(doctorId);
        if (q == null) return -1;
        int pos = 1;
        for (String id : q) {
            if (id.equals(appointmentId)) return pos;
            pos++;
        }
        return -1;
    }

    public List<String> getQueueSnapshot(String doctorId) {
        ArrayDeque<String> q = queues.get(doctorId);
        if (q == null) return Collections.emptyList();
        return new ArrayList<>(q);
    }

    public int getQueueSize(String doctorId) {
        ArrayDeque<String> q = queues.get(doctorId);
        return q == null ? 0 : q.size();
    }
}
