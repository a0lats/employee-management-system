package model;

/** A logged-on user. empId is null for the HR Admin account. */
public class User {
    private final int userId;
    private final String username;
    private final Role role;
    private final Integer empId;

    public User(int userId, String username, Role role, Integer empId) {
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.empId = empId;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public Integer getEmpId() { return empId; }

    public boolean isAdmin() {
        return role == Role.HR_ADMIN;
    }
}
