package dao;

import java.sql.SQLException;
import java.util.Optional;

/** Database operations on logon accounts. */
public interface UserDAO {
    /** Returns {userID, username, password_hash, salt, role, empID, failed_attempts} or empty. */
    Optional<UserRecord> findByUsername(String username) throws SQLException;

    void setFailedAttempts(int userId, int attempts) throws SQLException;

    /** Raw row from the users table, used only inside the login process. */
    final class UserRecord {
        public final int userId;
        public final String username;
        public final String passwordHash;
        public final String salt;
        public final String role;
        public final Integer empId;
        public final int failedAttempts;

        public UserRecord(int userId, String username, String passwordHash, String salt,
                          String role, Integer empId, int failedAttempts) {
            this.userId = userId;
            this.username = username;
            this.passwordHash = passwordHash;
            this.salt = salt;
            this.role = role;
            this.empId = empId;
            this.failedAttempts = failedAttempts;
        }
    }
}
