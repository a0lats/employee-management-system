package service;

import dao.UserDAO;
import dao.UserDAO.UserRecord;
import exception.AccessDeniedException;
import model.Role;
import model.User;

import java.sql.SQLException;
import java.util.Optional;

/** Logon and role checks for HR Admin and general employees. */
public class AuthService {
    public static final int MAX_FAILED_ATTEMPTS = 3;

    private final UserDAO userDAO;
    private String lastMessage = "";

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /** Returns the user if the username and password match, otherwise empty. */
    public Optional<User> login(String username, String password) throws SQLException {
        Optional<UserRecord> found = userDAO.findByUsername(username == null ? "" : username.trim());
        if (!found.isPresent()) {
            lastMessage = "Invalid username or password.";
            return Optional.empty();
        }
        UserRecord r = found.get();
        if (r.failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lastMessage = "Account locked after " + MAX_FAILED_ATTEMPTS
                    + " failed attempts. Contact the HR Admin.";
            return Optional.empty();
        }
        if (!PasswordHasher.hash(r.salt, password == null ? "" : password).equals(r.passwordHash)) {
            userDAO.setFailedAttempts(r.userId, r.failedAttempts + 1);
            lastMessage = "Invalid username or password.";
            return Optional.empty();
        }
        userDAO.setFailedAttempts(r.userId, 0);
        lastMessage = "Welcome, " + r.username + ".";
        return Optional.of(new User(r.userId, r.username, Role.valueOf(r.role), r.empId));
    }

    public String getLastMessage() {
        return lastMessage;
    }

    /** Throws AccessDeniedException unless the user has the required role. */
    public static void require(User user, Role role) {
        if (user == null || user.getRole() != role) {
            throw new AccessDeniedException("Access denied: this action requires the " + role + " role.");
        }
    }
}
