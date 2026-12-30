package model;

/**
 * Patient subclass of User. Demonstrates inheritance and polymorphism.
 */
public class Patient extends User {
    private String phone;
    private String email;

    public Patient() {
        setRole("PATIENT");
    }

    public Patient(String username, String passwordHash, String salt, String fullName,
                   String phone, String email) {
        super(username, passwordHash, salt, fullName, "PATIENT");
        this.phone = phone;
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String toString() {
        return "Patient: " + getFullName() + " (" + getUsername() + ")";
    }
}
