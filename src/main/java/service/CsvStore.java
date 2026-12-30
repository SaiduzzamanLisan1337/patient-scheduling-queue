package service;

import model.*;
import util.PasswordUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Handles loading and saving of users, doctors and appointments to CSV files.
 * Demonstrates file I/O with java.nio.file and exception handling.
 */
public class CsvStore {

    private final Path dataDir;
    private final Path usersFile;
    private final Path doctorsFile;
    private final Path appointmentsFile;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public CsvStore(String dataDirectory) {
        this.dataDir = Paths.get(dataDirectory);
        this.usersFile = dataDir.resolve("users.csv");
        this.doctorsFile = dataDir.resolve("doctors.csv");
        this.appointmentsFile = dataDir.resolve("appointments.csv");
        ensureDataDir();
    }

    private void ensureDataDir() {
        try {
            if (!Files.exists(dataDir)) {
                Files.createDirectories(dataDir);
            }
        } catch (IOException e) {
            System.err.println("Warning: could not create data directory: " + e.getMessage());
        }
    }

    // ---------- Users ----------

    public Map<String, User> loadUsers() {
        Map<String, User> users = new HashMap<>();
        if (!Files.exists(usersFile)) {
            return users;
        }
        try (BufferedReader br = Files.newBufferedReader(usersFile, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.startsWith("username,")) continue; // skip header
                }
                if (line.trim().isEmpty()) continue;
                try {
                    String[] parts = splitCsv(line);
                    if (parts.length < 5) continue;
                    String username = parts[0];
                    String passwordHash = parts[1];
                    String salt = parts[2];
                    String fullName = parts[3];
                    String role = parts[4];
                    if ("STAFF".equalsIgnoreCase(role)) {
                        users.put(username, new Staff(username, passwordHash, salt, fullName));
                    } else if ("PATIENT".equalsIgnoreCase(role)) {
                        String phone = parts.length > 5 ? parts[5] : "";
                        String email = parts.length > 6 ? parts[6] : "";
                        users.put(username, new Patient(username, passwordHash, salt, fullName, phone, email));
                    }
                } catch (Exception e) {
                    System.err.println("Skipping corrupted user line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading users.csv: " + e.getMessage());
        }
        return users;
    }

    public void saveUsers(Map<String, User> users) {
        try (BufferedWriter bw = Files.newBufferedWriter(usersFile, StandardCharsets.UTF_8)) {
            bw.write("username,passwordHash,salt,fullName,role,phone,email");
            bw.newLine();
            for (User u : users.values()) {
                String phone = "";
                String email = "";
                if (u instanceof Patient p) {
                    phone = nullSafe(p.getPhone());
                    email = nullSafe(p.getEmail());
                }
                bw.write(escape(u.getUsername()) + ","
                        + escape(u.getPasswordHash()) + ","
                        + escape(u.getSalt()) + ","
                        + escape(u.getFullName()) + ","
                        + escape(u.getRole()) + ","
                        + escape(phone) + ","
                        + escape(email));
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing users.csv: " + e.getMessage());
        }
    }

    // ---------- Doctors ----------

    public Map<String, Doctor> loadDoctors() {
        Map<String, Doctor> doctors = new HashMap<>();
        if (!Files.exists(doctorsFile)) {
            return doctors;
        }
        try (BufferedReader br = Files.newBufferedReader(doctorsFile, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.startsWith("id,")) continue;
                }
                if (line.trim().isEmpty()) continue;
                try {
                    String[] parts = splitCsv(line);
                    if (parts.length < 6) continue;
                    String id = parts[0];
                    String name = parts[1];
                    String specialty = parts[2];
                    LocalTime start = LocalTime.parse(parts[3], TIME_FMT);
                    LocalTime end = LocalTime.parse(parts[4], TIME_FMT);
                    List<String> days = new ArrayList<>();
                    if (parts[5] != null && !parts[5].isEmpty()) {
                        for (String d : parts[5].split("\\|")) {
                            if (!d.trim().isEmpty()) days.add(d.trim().toUpperCase());
                        }
                    }
                    doctors.put(id, new Doctor(id, name, specialty, start, end, days));
                } catch (Exception e) {
                    System.err.println("Skipping corrupted doctor line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading doctors.csv: " + e.getMessage());
        }
        return doctors;
    }

    public void saveDoctors(Map<String, Doctor> doctors) {
        try (BufferedWriter bw = Files.newBufferedWriter(doctorsFile, StandardCharsets.UTF_8)) {
            bw.write("id,name,specialty,workStart,workEnd,availableDays");
            bw.newLine();
            for (Doctor d : doctors.values()) {
                String days = String.join("|", d.getAvailableDays());
                bw.write(escape(d.getId()) + ","
                        + escape(d.getName()) + ","
                        + escape(d.getSpecialty()) + ","
                        + d.getWorkStart().format(TIME_FMT) + ","
                        + d.getWorkEnd().format(TIME_FMT) + ","
                        + escape(days));
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing doctors.csv: " + e.getMessage());
        }
    }

    // ---------- Appointments ----------

    public List<Appointment> loadAppointments() {
        List<Appointment> list = new ArrayList<>();
        if (!Files.exists(appointmentsFile)) {
            return list;
        }
        try (BufferedReader br = Files.newBufferedReader(appointmentsFile, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) {
                    first = false;
                    if (line.startsWith("id,")) continue;
                }
                if (line.trim().isEmpty()) continue;
                try {
                    String[] parts = splitCsv(line);
                    if (parts.length < 6) continue;
                    String id = parts[0];
                    String patient = parts[1];
                    String doctorId = parts[2];
                    LocalDate date = LocalDate.parse(parts[3], DATE_FMT);
                    LocalTime start = LocalTime.parse(parts[4], TIME_FMT);
                    Appointment.Status status = Appointment.Status.valueOf(parts[5]);
                    list.add(new Appointment(id, patient, doctorId, date, start, status));
                } catch (Exception e) {
                    System.err.println("Skipping corrupted appointment line: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading appointments.csv: " + e.getMessage());
        }
        return list;
    }

    public void saveAppointments(List<Appointment> appointments) {
        try (BufferedWriter bw = Files.newBufferedWriter(appointmentsFile, StandardCharsets.UTF_8)) {
            bw.write("id,patientUsername,doctorId,date,startTime,status");
            bw.newLine();
            for (Appointment a : appointments) {
                bw.write(escape(a.getId()) + ","
                        + escape(a.getPatientUsername()) + ","
                        + escape(a.getDoctorId()) + ","
                        + a.getDate().format(DATE_FMT) + ","
                        + a.getStartTime().format(TIME_FMT) + ","
                        + a.getStatus().name());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error writing appointments.csv: " + e.getMessage());
        }
    }

    // ---------- Helpers ----------

    private static String[] splitCsv(String line) {
        // Simple CSV split that respects quoted fields
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result.toArray(new String[0]);
    }

    private static String escape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    /**
     * Seeds default data if files are empty (first run).
     */
    public void seedIfEmpty(Map<String, User> users, Map<String, Doctor> doctors) {
        if (!users.isEmpty()) return;

        // Default staff
        String salt1 = PasswordUtil.generateSalt();
        users.put("admin", new Staff("admin", PasswordUtil.hashPassword("admin123", salt1), salt1, "Clinic Admin"));
        String salt2 = PasswordUtil.generateSalt();
        users.put("nurse1", new Staff("nurse1", PasswordUtil.hashPassword("nurse123", salt2), salt2, "Nurse Sarah"));

        // Default patients
        String salt3 = PasswordUtil.generateSalt();
        users.put("john", new Patient("john", PasswordUtil.hashPassword("pass1234", salt3), salt3,
                "John Doe", "555-0101", "john@example.com"));
        String salt4 = PasswordUtil.generateSalt();
        users.put("mary", new Patient("mary", PasswordUtil.hashPassword("pass1234", salt4), salt4,
                "Mary Smith", "555-0102", "mary@example.com"));

        // Default doctors
        doctors.put("D001", new Doctor("D001", "Alice Brown", "General Practice",
                LocalTime.of(9, 0), LocalTime.of(17, 0),
                Arrays.asList("MON", "TUE", "WED", "THU", "FRI")));
        doctors.put("D002", new Doctor("D002", "Bob Wilson", "Cardiology",
                LocalTime.of(10, 0), LocalTime.of(16, 0),
                Arrays.asList("MON", "WED", "FRI")));
        doctors.put("D003", new Doctor("D003", "Carol Lee", "Dermatology",
                LocalTime.of(9, 0), LocalTime.of(15, 0),
                Arrays.asList("TUE", "THU")));

        saveUsers(users);
        saveDoctors(doctors);
        System.out.println("Seeded default users and doctors. Default logins:");
        System.out.println("  Staff  -> admin / admin123   or   nurse1 / nurse123");
        System.out.println("  Patient-> john / pass1234    or   mary / pass1234");
    }
}
