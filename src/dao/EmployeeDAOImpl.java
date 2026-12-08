package dao;

import model.Address;
import model.Demographics;
import model.Employee;
import model.SearchType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** MySQL implementation of EmployeeDAO. Every statement uses PreparedStatement parameters. */
public class EmployeeDAOImpl extends BaseDAO implements EmployeeDAO {

    private static final String SELECT_FULL =
            "SELECT e.empID, e.Fname, e.Lname, e.email, e.HireDate, e.Salary, e.SSN, "
          + "jt.job_titleID, jt.job_title, d.divID, d.Name AS division, "
          + "a.street, c.city_name, s.state_abbrev, a.zip, "
          + "dm.DOB, dm.mobile_phone, dm.emergency_contact_name, dm.emergency_contact_mobile "
          + "FROM employees e "
          + "LEFT JOIN employee_job_titles ejt ON ejt.empID = e.empID "
          + "LEFT JOIN job_titles jt ON jt.job_titleID = ejt.job_titleID "
          + "LEFT JOIN employee_division ed ON ed.empID = e.empID "
          + "LEFT JOIN division d ON d.divID = ed.divID "
          + "LEFT JOIN addresses a ON a.empID = e.empID "
          + "LEFT JOIN cities c ON c.cityID = a.cityID "
          + "LEFT JOIN states s ON s.stateID = a.stateID "
          + "LEFT JOIN demographics dm ON dm.empID = e.empID ";

    public EmployeeDAOImpl(Connection conn) {
        super(conn);
    }

    @Override
    public Optional<Employee> findById(int empId) throws SQLException {
        List<Employee> list = query(SELECT_FULL + "WHERE e.empID = ?", empId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Employee> search(SearchType type, String value) throws SQLException {
        switch (type) {
            case NAME:
                String like = "%" + value.trim() + "%";
                return query(SELECT_FULL
                        + "WHERE CONCAT(e.Fname, ' ', e.Lname) LIKE ? OR e.Fname LIKE ? OR e.Lname LIKE ? "
                        + "ORDER BY e.Lname, e.Fname", like, like, like);
            case DOB:
                return query(SELECT_FULL + "WHERE dm.DOB = ? ORDER BY e.empID",
                        Date.valueOf(LocalDate.parse(value.trim())));
            case SSN:
                return query(SELECT_FULL + "WHERE e.SSN = ? ORDER BY e.empID", value.trim());
            case EMP_ID:
            default:
                return query(SELECT_FULL + "WHERE e.empID = ?", Integer.parseInt(value.trim()));
        }
    }

    @Override
    public List<Employee> findAllOrderedByJobTitle() throws SQLException {
        return query(SELECT_FULL + "ORDER BY jt.job_title, e.Lname, e.Fname");
    }

    @Override
    public List<Employee> findHiredBetween(LocalDate from, LocalDate to) throws SQLException {
        return query(SELECT_FULL + "WHERE e.HireDate BETWEEN ? AND ? ORDER BY e.HireDate, e.empID",
                Date.valueOf(from), Date.valueOf(to));
    }

    @Override
    public List<Employee> findBySalaryRange(BigDecimal min, BigDecimal max) throws SQLException {
        return query(SELECT_FULL + "WHERE e.Salary BETWEEN ? AND ? ORDER BY e.empID", min, max);
    }

    @Override
    public int insert(Employee e) throws SQLException {
        return inTransaction(() -> {
            int newId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO employees (Fname, Lname, email, HireDate, Salary, SSN) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, e.getFirstName());
                ps.setString(2, e.getLastName());
                ps.setString(3, e.getEmail());
                ps.setDate(4, Date.valueOf(e.getHireDate()));
                ps.setBigDecimal(5, e.getSalary());
                ps.setString(6, e.getSsn());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    newId = keys.getInt(1);   // AUTO_INCREMENT empID
                }
            }
            e.setEmpId(newId);
            saveRelatedRows(e);
            return newId;
        });
    }

    @Override
    public int update(Employee e) throws SQLException {
        return inTransaction(() -> {
            int rows = execute("UPDATE employees SET Fname = ?, Lname = ?, email = ?, HireDate = ?, "
                            + "Salary = ?, SSN = ? WHERE empID = ?",
                    e.getFirstName(), e.getLastName(), e.getEmail(), Date.valueOf(e.getHireDate()),
                    e.getSalary(), e.getSsn(), e.getEmpId());
            saveRelatedRows(e);
            return rows;
        });
    }

    /** Inserts or updates the job title, division, address and demographics rows for one employee. */
    private void saveRelatedRows(Employee e) throws SQLException {
        execute("INSERT INTO employee_job_titles (empID, job_titleID) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE job_titleID = VALUES(job_titleID)", e.getEmpId(), e.getJobTitleId());
        execute("INSERT INTO employee_division (empID, divID) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE divID = VALUES(divID)", e.getEmpId(), e.getDivisionId());

        Address a = e.getAddress();
        int cityId = getOrCreateCityId(a.getCity());
        int stateId = getStateId(a.getState());
        execute("INSERT INTO addresses (empID, street, cityID, stateID, zip) VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE street = VALUES(street), cityID = VALUES(cityID), "
                + "stateID = VALUES(stateID), zip = VALUES(zip)",
                e.getEmpId(), a.getStreet(), cityId, stateId, a.getZip());

        Demographics d = e.getDemographics();
        execute("INSERT INTO demographics (empID, DOB, mobile_phone, emergency_contact_name, "
                + "emergency_contact_mobile) VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE DOB = VALUES(DOB), mobile_phone = VALUES(mobile_phone), "
                + "emergency_contact_name = VALUES(emergency_contact_name), "
                + "emergency_contact_mobile = VALUES(emergency_contact_mobile)",
                e.getEmpId(), Date.valueOf(d.getDob()), d.getMobilePhone(),
                d.getEmergencyContactName(), d.getEmergencyContactMobile());
    }

    @Override
    public int delete(int empId) throws SQLException {
        return inTransaction(() -> {
            // child rows first so no orphan records are left behind
            execute("DELETE FROM users WHERE empID = ?", empId);
            execute("DELETE FROM payroll WHERE empID = ?", empId);
            execute("DELETE FROM addresses WHERE empID = ?", empId);
            execute("DELETE FROM demographics WHERE empID = ?", empId);
            execute("DELETE FROM employee_job_titles WHERE empID = ?", empId);
            execute("DELETE FROM employee_division WHERE empID = ?", empId);
            return execute("DELETE FROM employees WHERE empID = ?", empId);
        });
    }

    @Override
    public int raiseSalaries(BigDecimal percent, BigDecimal min, BigDecimal max) throws SQLException {
        return inTransaction(() -> execute(
                "UPDATE employees SET Salary = ROUND(Salary * (1 + ? / 100), 2) WHERE Salary BETWEEN ? AND ?",
                percent, min, max));
    }

    @Override
    public boolean ssnExists(String ssn, int excludeEmpId) throws SQLException {
        return exists("SELECT 1 FROM employees WHERE SSN = ? AND empID <> ?", ssn, excludeEmpId);
    }

    @Override
    public boolean emailExists(String email, int excludeEmpId) throws SQLException {
        return exists("SELECT 1 FROM employees WHERE email = ? AND empID <> ?", email, excludeEmpId);
    }

    @Override
    public boolean stateExists(String stateAbbrev) throws SQLException {
        return exists("SELECT 1 FROM states WHERE state_abbrev = ?", stateAbbrev);
    }

    @Override
    public Map<Integer, String> findAllJobTitles() throws SQLException {
        return idNameMap("SELECT job_titleID, job_title FROM job_titles ORDER BY job_titleID");
    }

    @Override
    public Map<Integer, String> findAllDivisions() throws SQLException {
        return idNameMap("SELECT divID, Name FROM division ORDER BY divID");
    }

    // ----- helpers -----

    private int getOrCreateCityId(String cityName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT cityID FROM cities WHERE city_name = ?")) {
            ps.setString(1, cityName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO cities (city_name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cityName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private int getStateId(String abbrev) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT stateID FROM states WHERE state_abbrev = ?")) {
            ps.setString(1, abbrev);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Unknown state: " + abbrev);
    }

    private List<Employee> query(String sql, Object... params) throws SQLException {
        List<Employee> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    private int execute(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    private boolean exists(String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Map<Integer, String> idNameMap(String sql) throws SQLException {
        Map<Integer, String> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), rs.getString(2));
            }
        }
        return map;
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    private static Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setEmpId(rs.getInt("empID"));
        e.setFirstName(rs.getString("Fname"));
        e.setLastName(rs.getString("Lname"));
        e.setEmail(rs.getString("email"));
        Date hire = rs.getDate("HireDate");
        e.setHireDate(hire == null ? null : hire.toLocalDate());
        e.setSalary(rs.getBigDecimal("Salary"));
        e.setSsn(rs.getString("SSN"));
        e.setJobTitleId(rs.getInt("job_titleID"));
        e.setJobTitle(rs.getString("job_title"));
        e.setDivisionId(rs.getInt("divID"));
        e.setDivision(rs.getString("division"));
        e.setAddress(new Address(rs.getString("street"), rs.getString("city_name"),
                rs.getString("state_abbrev"), rs.getString("zip")));
        Date dob = rs.getDate("DOB");
        e.setDemographics(new Demographics(dob == null ? null : dob.toLocalDate(),
                rs.getString("mobile_phone"), rs.getString("emergency_contact_name"),
                rs.getString("emergency_contact_mobile")));
        return e;
    }
}
