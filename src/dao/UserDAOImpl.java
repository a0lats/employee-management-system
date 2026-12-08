package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** MySQL implementation of UserDAO. */
public class UserDAOImpl extends BaseDAO implements UserDAO {

    public UserDAOImpl(Connection conn) {
        super(conn);
    }

    @Override
    public Optional<UserRecord> findByUsername(String username) throws SQLException {
        String sql = "SELECT userID, username, password_hash, salt, role, empID, failed_attempts "
                + "FROM users WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                int empId = rs.getInt("empID");
                Integer emp = rs.wasNull() ? null : empId;
                return Optional.of(new UserRecord(rs.getInt("userID"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("salt"), rs.getString("role"),
                        emp, rs.getInt("failed_attempts")));
            }
        }
    }

    @Override
    public void setFailedAttempts(int userId, int attempts) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET failed_attempts = ? WHERE userID = ?")) {
            ps.setInt(1, attempts);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }
}
