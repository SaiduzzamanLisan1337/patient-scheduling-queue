package service;

import model.Patient;
import model.Staff;
import model.User;
import util.InputValidator;
import util.PasswordUtil;

import java.util.Map;

/**
 * Handles login, registration and role checks.
 */
public class AuthenticationService {

    private final Map<String, User> users;
    private final CsvStore store;
    private User currentUser;

    public AuthenticationService(Map<String, User> users, CsvStore store) {
        this.users = users;
        this.store = store;
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public void logout() {
        currentUser = null;
    }

    public boolean login(String username, String password) {
        User user = users.get(username);
        if (user == null) {
            return false;
        }
        if (PasswordUtil.verify(password, user.getSalt(), user.getPasswordHash())) {
            currentUser = user;
            return true;
        }
        return false;
    }

    /**
     * Register a new patient account.
     */
    public String registerPatient(String username, String password, String fullName,
                                  String phone, String email) {
        if (!InputValidator.isValidUsername(username)) {
            return "Invalid username. Use 3-20 alphanumeric characters or underscore.";
        }
        if (users.containsKey(username)) {
            return "Username already exists.";
        }
        if (!InputValidator.isValidPassword(password)) {
            return "Password must be 4-40 characters.";
        }
        if (!InputValidator.isValidName(fullName)) {
            return "Invalid full name.";
        }
        if (phone != null && !phone.isEmpty() && !InputValidator.isValidPhone(phone)) {
            return "Invalid phone number.";
        }
        if (email != null && !email.isEmpty() && !InputValidator.isValidEmail(email)) {
            return "Invalid email address.";
        }

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);
        Patient patient = new Patient(username, hash, salt, fullName.trim(),
                phone == null ? "" : phone.trim(),
                email == null ? "" : email.trim());
        users.put(username, patient);
        store.saveUsers(users);
        return null; // success
    }

    /**
     * Staff can register another staff member.
     */
    public String registerStaff(String username, String password, String fullName) {
        if (!InputValidator.isValidUsername(username)) {
            return "Invalid username. Use 3-20 alphanumeric characters or underscore.";
        }
        if (users.containsKey(username)) {
            return "Username already exists.";
        }
        if (!InputValidator.isValidPassword(password)) {
            return "Password must be 4-40 characters.";
        }
        if (!InputValidator.isValidName(fullName)) {
            return "Invalid full name.";
        }

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);
        Staff staff = new Staff(username, hash, salt, fullName.trim());
        users.put(username, staff);
        store.saveUsers(users);
        return null;
    }
}
