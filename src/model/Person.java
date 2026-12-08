package model;

/** Abstract base class for any person stored in the system. */
public abstract class Person {
    protected String firstName;
    protected String lastName;
    protected String email;

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** Each kind of person describes itself in one line for search results. */
    public abstract String toSummary();
}
