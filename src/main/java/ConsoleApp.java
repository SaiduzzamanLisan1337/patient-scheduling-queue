import model.*;
import service.*;
import util.InputValidator;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Main console application entry point.
 * Patient Scheduling and Queue Management System.
 */
public class ConsoleApp {

    private final Scanner scanner;
    private final CsvStore store;
    private final Map<String, User> users;
    private final Map<String, Doctor> doctors;
    private final List<Appointment> appointments;
    private final AuthenticationService authService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public ConsoleApp() {
        this.scanner = new Scanner(System.in);
        // Data directory relative to working directory (project root or where you run)
        this.store = new CsvStore("data");
        this.users = store.loadUsers();
        this.doctors = store.loadDoctors();
        this.appointments = store.loadAppointments();
        store.seedIfEmpty(users, doctors);

        this.authService = new AuthenticationService(users, store);
        this.appointmentService = new AppointmentService(appointments, doctors, store);
        this.queueService = new QueueService(appointmentService, store);
    }

    public static void main(String[] args) {
        ConsoleApp app = new ConsoleApp();
        app.run();
    }

    public void run() {
        System.out.println("=================================================");
        System.out.println("  Patient Scheduling & Queue Management System");
        System.out.println("=================================================");
        boolean running = true;
        while (running) {
            if (!authService.isLoggedIn()) {
                running = showLoginMenu();
            } else {
                User user = authService.getCurrentUser();
                if (user.isStaff()) {
                    showStaffMenu();
                } else {
                    showPatientMenu();
                }
            }
        }
        System.out.println("Goodbye!");
        scanner.close();
    }

    // ==================== LOGIN / REGISTER ====================

    private boolean showLoginMenu() {
        System.out.println("\n--- Main Menu ---");
        System.out.println("1. Login");
        System.out.println("2. Register as Patient");
        System.out.println("0. Exit");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                doLogin();
                break;
            case "2":
                doRegisterPatient();
                break;
            case "0":
                return false;
            default:
                System.out.println("Invalid option. Please try again.");
        }
        return true;
    }

    private void doLogin() {
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();
        if (authService.login(username, password)) {
            System.out.println("Welcome, " + authService.getCurrentUser().getFullName() + "!");
        } else {
            System.out.println("Invalid username or password.");
        }
    }

    private void doRegisterPatient() {
        System.out.print("Choose username (3-20 chars, alphanumeric/_): ");
        String username = scanner.nextLine().trim();
        System.out.print("Password (4-40 chars): ");
        String password = scanner.nextLine();
        System.out.print("Full name: ");
        String fullName = scanner.nextLine().trim();
        System.out.print("Phone (optional): ");
        String phone = scanner.nextLine().trim();
        System.out.print("Email (optional): ");
        String email = scanner.nextLine().trim();

        String error = authService.registerPatient(username, password, fullName, phone, email);
        if (error == null) {
            System.out.println("Registration successful! You can now log in.");
        } else {
            System.out.println("Registration failed: " + error);
        }
    }

    // ==================== STAFF MENU ====================

    private void showStaffMenu() {
        System.out.println("\n--- Staff Menu (" + authService.getCurrentUser().getFullName() + ") ---");
        System.out.println("1. Manage Doctors");
        System.out.println("2. View Doctor Schedule / Available Slots");
        System.out.println("3. View Today's Appointments");
        System.out.println("4. Check-in Patient");
        System.out.println("5. Call Next Patient");
        System.out.println("6. Complete Appointment");
        System.out.println("7. Mark No-Show / Cancel from Queue");
        System.out.println("8. View Queue Status");
        System.out.println("9. Register New Staff");
        System.out.println("0. Logout");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                manageDoctors();
                break;
            case "2":
                viewDoctorSchedule();
                break;
            case "3":
                viewTodaysAppointments();
                break;
            case "4":
                checkInPatient();
                break;
            case "5":
                callNextPatient();
                break;
            case "6":
                completeAppointment();
                break;
            case "7":
                markNoShowOrCancel();
                break;
            case "8":
                viewQueueStatus();
                break;
            case "9":
                registerStaff();
                break;
            case "0":
                authService.logout();
                System.out.println("Logged out.");
                break;
            default:
                System.out.println("Invalid option.");
        }
    }

    private void manageDoctors() {
        System.out.println("\n-- Manage Doctors --");
        System.out.println("1. List all doctors");
        System.out.println("2. Add doctor");
        System.out.println("3. Modify doctor");
        System.out.println("0. Back");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();
        switch (choice) {
            case "1":
                listDoctors();
                break;
            case "2":
                addDoctor();
                break;
            case "3":
                modifyDoctor();
                break;
            default:
                break;
        }
    }

    private void listDoctors() {
        List<Doctor> list = appointmentService.getAllDoctors();
        if (list.isEmpty()) {
            System.out.println("No doctors registered.");
            return;
        }
        System.out.println("\nDoctors:");
        for (Doctor d : list) {
            System.out.println("  " + d);
        }
    }

    private void addDoctor() {
        System.out.print("Doctor ID (e.g. D004): ");
        String id = scanner.nextLine().trim().toUpperCase();
        if (!InputValidator.isValidDoctorId(id)) {
            System.out.println("Invalid ID format. Use D followed by 3-5 digits.");
            return;
        }
        if (doctors.containsKey(id)) {
            System.out.println("Doctor ID already exists.");
            return;
        }
        System.out.print("Full name: ");
        String name = scanner.nextLine().trim();
        if (!InputValidator.isValidName(name)) {
            System.out.println("Invalid name.");
            return;
        }
        System.out.print("Specialty: ");
        String specialty = scanner.nextLine().trim();
        System.out.print("Work start (HH:mm, e.g. 09:00): ");
        LocalTime start = InputValidator.parseTime(scanner.nextLine());
        System.out.print("Work end (HH:mm, e.g. 17:00): ");
        LocalTime end = InputValidator.parseTime(scanner.nextLine());
        if (start == null || end == null || !end.isAfter(start)) {
            System.out.println("Invalid work hours.");
            return;
        }
        System.out.print("Available days (comma-separated: MON,TUE,WED,THU,FRI,SAT,SUN): ");
        String daysStr = scanner.nextLine().trim().toUpperCase();
        List<String> days = new ArrayList<>();
        for (String d : daysStr.split(",")) {
            String t = d.trim();
            if (t.length() >= 3) days.add(t.substring(0, 3));
        }
        if (days.isEmpty()) {
            System.out.println("At least one day is required.");
            return;
        }
        Doctor doc = new Doctor(id, name, specialty, start, end, days);
        appointmentService.addDoctor(doc);
        System.out.println("Doctor added successfully.");
    }

    private void modifyDoctor() {
        System.out.print("Doctor ID to modify: ");
        String id = scanner.nextLine().trim().toUpperCase();
        Doctor doc = doctors.get(id);
        if (doc == null) {
            System.out.println("Doctor not found.");
            return;
        }
        System.out.println("Current: " + doc);
        System.out.print("New name (Enter to keep): ");
        String name = scanner.nextLine().trim();
        if (!name.isEmpty() && InputValidator.isValidName(name)) {
            doc.setName(name);
        }
        System.out.print("New specialty (Enter to keep): ");
        String specialty = scanner.nextLine().trim();
        if (!specialty.isEmpty()) {
            doc.setSpecialty(specialty);
        }
        System.out.print("New work start HH:mm (Enter to keep): ");
        String startStr = scanner.nextLine().trim();
        if (!startStr.isEmpty()) {
            LocalTime t = InputValidator.parseTime(startStr);
            if (t != null) doc.setWorkStart(t);
        }
        System.out.print("New work end HH:mm (Enter to keep): ");
        String endStr = scanner.nextLine().trim();
        if (!endStr.isEmpty()) {
            LocalTime t = InputValidator.parseTime(endStr);
            if (t != null) doc.setWorkEnd(t);
        }
        System.out.print("New available days (comma-separated, Enter to keep): ");
        String daysStr = scanner.nextLine().trim().toUpperCase();
        if (!daysStr.isEmpty()) {
            List<String> days = new ArrayList<>();
            for (String d : daysStr.split(",")) {
                String t = d.trim();
                if (t.length() >= 3) days.add(t.substring(0, 3));
            }
            if (!days.isEmpty()) doc.setAvailableDays(days);
        }
        appointmentService.updateDoctor(doc);
        System.out.println("Doctor updated.");
    }

    private void viewDoctorSchedule() {
        listDoctors();
        System.out.print("Doctor ID: ");
        String id = scanner.nextLine().trim().toUpperCase();
        Doctor doc = doctors.get(id);
        if (doc == null) {
            System.out.println("Doctor not found.");
            return;
        }
        System.out.print("Date (yyyy-MM-dd): ");
        LocalDate date = InputValidator.parseDate(scanner.nextLine());
        if (date == null) {
            System.out.println("Invalid date format.");
            return;
        }
        List<LocalTime> slots = appointmentService.getAvailableSlots(id, date);
        System.out.println("Available slots for " + doc.getName() + " on " + date + ":");
        if (slots.isEmpty()) {
            System.out.println("  (none)");
        } else {
            for (LocalTime t : slots) {
                System.out.println("  " + t.format(TIME_FMT) + " - " + t.plusMinutes(30).format(TIME_FMT));
            }
        }
        List<Appointment> booked = appointmentService.getAppointmentsForDoctorOnDate(id, date);
        if (!booked.isEmpty()) {
            System.out.println("Existing appointments:");
            for (Appointment a : booked) {
                System.out.println("  " + a);
            }
        }
    }

    private void viewTodaysAppointments() {
        LocalDate today = LocalDate.now();
        System.out.println("\nAppointments for today (" + today + "):");
        boolean found = false;
        for (Doctor d : doctors.values()) {
            List<Appointment> list = appointmentService.getAppointmentsForDoctorOnDate(d.getId(), today);
            if (!list.isEmpty()) {
                found = true;
                System.out.println("  Dr. " + d.getName() + ":");
                for (Appointment a : list) {
                    System.out.println("    " + a);
                }
            }
        }
        if (!found) {
            System.out.println("  No appointments today.");
        }
    }

    private void checkInPatient() {
        System.out.print("Appointment ID to check in: ");
        String id = scanner.nextLine().trim().toUpperCase();
        String error = queueService.checkIn(id);
        if (error == null) {
            System.out.println("Patient checked in successfully.");
        } else {
            System.out.println("Error: " + error);
        }
    }

    private void callNextPatient() {
        System.out.print("Doctor ID: ");
        String doctorId = scanner.nextLine().trim().toUpperCase();
        if (!doctors.containsKey(doctorId)) {
            System.out.println("Doctor not found.");
            return;
        }
        Appointment next = queueService.callNext(doctorId);
        if (next == null) {
            System.out.println("Queue is empty for this doctor.");
        } else {
            System.out.println("Now calling: " + next);
            User patient = users.get(next.getPatientUsername());
            if (patient != null) {
                System.out.println("Patient: " + patient.getFullName());
            }
        }
    }

    private void completeAppointment() {
        System.out.print("Appointment ID to complete: ");
        String id = scanner.nextLine().trim().toUpperCase();
        String error = queueService.completeAppointment(id);
        if (error == null) {
            System.out.println("Appointment marked as COMPLETED.");
        } else {
            System.out.println("Error: " + error);
        }
    }

    private void markNoShowOrCancel() {
        System.out.print("Appointment ID: ");
        String id = scanner.nextLine().trim().toUpperCase();
        System.out.print("1 = No-Show, 2 = Cancel: ");
        String c = scanner.nextLine().trim();
        boolean noShow = "1".equals(c);
        String error = queueService.markNoShowOrCancelFromQueue(id, noShow);
        if (error == null) {
            System.out.println("Updated to " + (noShow ? "NO_SHOW" : "CANCELLED") + ".");
        } else {
            System.out.println("Error: " + error);
        }
    }

    private void viewQueueStatus() {
        System.out.println("\n--- Queue Status ---");
        for (Doctor d : doctors.values()) {
            int size = queueService.getQueueSize(d.getId());
            List<String> snapshot = queueService.getQueueSnapshot(d.getId());
            System.out.println("Dr. " + d.getName() + " (" + d.getId() + "): " + size + " waiting");
            int pos = 1;
            for (String apptId : snapshot) {
                Appointment a = appointmentService.findById(apptId);
                String name = a != null ? a.getPatientUsername() : apptId;
                System.out.println("  " + pos + ". " + apptId + " - " + name);
                pos++;
            }
        }
    }

    private void registerStaff() {
        System.out.print("New staff username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();
        System.out.print("Full name: ");
        String fullName = scanner.nextLine().trim();
        String error = authService.registerStaff(username, password, fullName);
        if (error == null) {
            System.out.println("Staff account created.");
        } else {
            System.out.println("Error: " + error);
        }
    }

    // ==================== PATIENT MENU ====================

    private void showPatientMenu() {
        System.out.println("\n--- Patient Menu (" + authService.getCurrentUser().getFullName() + ") ---");
        System.out.println("1. Search Doctors / View Available Times");
        System.out.println("2. Book Appointment");
        System.out.println("3. View My Appointments");
        System.out.println("4. Cancel Appointment");
        System.out.println("5. Reschedule Appointment");
        System.out.println("6. View My Queue Position");
        System.out.println("0. Logout");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                patientSearchDoctors();
                break;
            case "2":
                patientBookAppointment();
                break;
            case "3":
                patientViewAppointments();
                break;
            case "4":
                patientCancelAppointment();
                break;
            case "5":
                patientReschedule();
                break;
            case "6":
                patientViewQueuePosition();
                break;
            case "0":
                authService.logout();
                System.out.println("Logged out.");
                break;
            default:
                System.out.println("Invalid option.");
        }
    }

    private void patientSearchDoctors() {
        System.out.println("1. List all doctors");
        System.out.println("2. Search by specialty");
        System.out.println("3. Search by doctor ID");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();
        List<Doctor> results = new ArrayList<>();
        switch (choice) {
            case "1":
                results = appointmentService.getAllDoctors();
                break;
            case "2":
                System.out.print("Specialty keyword: ");
                String spec = scanner.nextLine().trim();
                results = appointmentService.findDoctorsBySpecialty(spec);
                break;
            case "3":
                System.out.print("Doctor ID: ");
                String id = scanner.nextLine().trim().toUpperCase();
                Doctor d = appointmentService.findDoctorById(id);
                if (d != null) results.add(d);
                break;
            default:
                System.out.println("Invalid choice.");
                return;
        }
        if (results.isEmpty()) {
            System.out.println("No doctors found.");
            return;
        }
        for (Doctor doc : results) {
            System.out.println("  " + doc);
        }
        System.out.print("Enter doctor ID to see available slots (or Enter to skip): ");
        String did = scanner.nextLine().trim().toUpperCase();
        if (did.isEmpty()) return;
        Doctor selected = appointmentService.findDoctorById(did);
        if (selected == null) {
            System.out.println("Doctor not found.");
            return;
        }
        System.out.print("Date (yyyy-MM-dd): ");
        LocalDate date = InputValidator.parseDate(scanner.nextLine());
        if (date == null) {
            System.out.println("Invalid date.");
            return;
        }
        List<LocalTime> slots = appointmentService.getAvailableSlots(did, date);
        System.out.println("Available slots:");
        if (slots.isEmpty()) {
            System.out.println("  (none)");
        } else {
            for (LocalTime t : slots) {
                System.out.println("  " + t.format(TIME_FMT));
            }
        }
    }

    private void patientBookAppointment() {
        listDoctors();
        System.out.print("Doctor ID: ");
        String doctorId = scanner.nextLine().trim().toUpperCase();
        if (!doctors.containsKey(doctorId)) {
            System.out.println("Doctor not found.");
            return;
        }
        System.out.print("Date (yyyy-MM-dd): ");
        LocalDate date = InputValidator.parseDate(scanner.nextLine());
        if (date == null) {
            System.out.println("Invalid date format. Use yyyy-MM-dd.");
            return;
        }
        List<LocalTime> slots = appointmentService.getAvailableSlots(doctorId, date);
        if (slots.isEmpty()) {
            System.out.println("No available slots on that day.");
            return;
        }
        System.out.println("Available times:");
        for (int i = 0; i < slots.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + slots.get(i).format(TIME_FMT));
        }
        System.out.print("Select slot number: ");
        String numStr = scanner.nextLine().trim();
        int idx;
        try {
            idx = Integer.parseInt(numStr) - 1;
        } catch (NumberFormatException e) {
            System.out.println("Invalid number.");
            return;
        }
        if (idx < 0 || idx >= slots.size()) {
            System.out.println("Out of range.");
            return;
        }
        LocalTime start = slots.get(idx);
        String username = authService.getCurrentUser().getUsername();
        String error = appointmentService.bookAppointment(username, doctorId, date, start);
        if (error == null) {
            System.out.println("Appointment booked successfully for " + date + " at " + start.format(TIME_FMT));
        } else {
            System.out.println("Booking failed: " + error);
        }
    }

    private void patientViewAppointments() {
        String username = authService.getCurrentUser().getUsername();
        List<Appointment> mine = appointmentService.getAppointmentsForPatient(username);
        if (mine.isEmpty()) {
            System.out.println("You have no appointments.");
            return;
        }
        System.out.println("\nYour appointments:");
        for (Appointment a : mine) {
            Doctor d = doctors.get(a.getDoctorId());
            String docName = d != null ? d.getName() : a.getDoctorId();
            System.out.println("  " + a.getId() + " | " + a.getDate() + " "
                    + a.getStartTime().format(TIME_FMT) + " | Dr. " + docName
                    + " | " + a.getStatus());
        }
    }

    private void patientCancelAppointment() {
        patientViewAppointments();
        System.out.print("Appointment ID to cancel: ");
        String id = scanner.nextLine().trim().toUpperCase();
        String error = appointmentService.cancelAppointment(id,
                authService.getCurrentUser().getUsername(), false);
        if (error == null) {
            System.out.println("Appointment cancelled.");
        } else {
            System.out.println("Error: " + error);
        }
    }

    private void patientReschedule() {
        patientViewAppointments();
        System.out.print("Appointment ID to reschedule: ");
        String id = scanner.nextLine().trim().toUpperCase();
        Appointment existing = appointmentService.findById(id);
        if (existing == null) {
            System.out.println("Not found.");
            return;
        }
        System.out.print("New date (yyyy-MM-dd): ");
        LocalDate newDate = InputValidator.parseDate(scanner.nextLine());
        if (newDate == null) {
            System.out.println("Invalid date.");
            return;
        }
        List<LocalTime> slots = appointmentService.getAvailableSlots(existing.getDoctorId(), newDate);
        // Also allow the current slot if same day
        if (slots.isEmpty()) {
            System.out.println("No available slots.");
            return;
        }
        System.out.println("Available times:");
        for (int i = 0; i < slots.size(); i++) {
            System.out.println("  " + (i + 1) + ". " + slots.get(i).format(TIME_FMT));
        }
        System.out.print("Select slot number: ");
        try {
            int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
            if (idx < 0 || idx >= slots.size()) {
                System.out.println("Out of range.");
                return;
            }
            String error = appointmentService.rescheduleAppointment(id,
                    authService.getCurrentUser().getUsername(), newDate, slots.get(idx));
            if (error == null) {
                System.out.println("Rescheduled successfully.");
            } else {
                System.out.println("Error: " + error);
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid number.");
        }
    }

    private void patientViewQueuePosition() {
        String username = authService.getCurrentUser().getUsername();
        LocalDate today = LocalDate.now();
        boolean found = false;
        for (Appointment a : appointmentService.getAppointmentsForPatient(username)) {
            if (!a.getDate().equals(today)) continue;
            if (a.getStatus() == Appointment.Status.CHECKED_IN
                    || a.getStatus() == Appointment.Status.IN_PROGRESS) {
                found = true;
                int pos = queueService.getQueuePosition(a.getDoctorId(), a.getId());
                Doctor d = doctors.get(a.getDoctorId());
                String docName = d != null ? d.getName() : a.getDoctorId();
                if (a.getStatus() == Appointment.Status.IN_PROGRESS) {
                    System.out.println("You are currently being seen by Dr. " + docName);
                } else if (pos > 0) {
                    System.out.println("Dr. " + docName + ": position " + pos
                            + " in queue (Appointment " + a.getId() + ")");
                } else {
                    System.out.println("Checked in for Dr. " + docName + " but not in active queue.");
                }
            } else if (a.getStatus() == Appointment.Status.BOOKED) {
                found = true;
                System.out.println("You have a BOOKED appointment today (" + a.getId()
                        + ") but have not checked in yet.");
            }
        }
        if (!found) {
            System.out.println("You have no active queue position for today.");
        }
    }
}
