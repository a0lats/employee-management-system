package dao;

import model.Employee;
import model.SearchType;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All database operations on employees and their related rows. */
public interface EmployeeDAO {
    Optional<Employee> findById(int empId) throws SQLException;

    List<Employee> search(SearchType type, String value) throws SQLException;

    List<Employee> findAllOrderedByJobTitle() throws SQLException;

    List<Employee> findHiredBetween(LocalDate from, LocalDate to) throws SQLException;

    List<Employee> findBySalaryRange(BigDecimal min, BigDecimal max) throws SQLException;

    /** Inserts a new employee; the database generates and returns the empID. */
    int insert(Employee e) throws SQLException;

    int update(Employee e) throws SQLException;

    int delete(int empId) throws SQLException;

    /** Raises every salary between min and max (inclusive) by percent. Returns rows updated. */
    int raiseSalaries(BigDecimal percent, BigDecimal min, BigDecimal max) throws SQLException;

    boolean ssnExists(String ssn, int excludeEmpId) throws SQLException;

    boolean emailExists(String email, int excludeEmpId) throws SQLException;

    boolean stateExists(String stateAbbrev) throws SQLException;

    Map<Integer, String> findAllJobTitles() throws SQLException;

    Map<Integer, String> findAllDivisions() throws SQLException;
}
