package model;

/**
 * Staff subclass of User. Demonstrates inheritance.
 */
public class Staff extends User {

    public Staff() {
        setRole("STAFF");
    }

    public Staff(String username, String passwordHash, String salt, String fullName) {
        super(username, passwordHash, salt, fullName, "STAFF");
    }

    @Override
    public String toString() {
        return "Staff: " + getFullName() + " (" + getUsername() + ")";
    }
}
