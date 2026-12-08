package service;

import dao.EmployeeDAO;
import dao.PayrollDAO;
import exception.AccessDeniedException;
import exception.ValidationException;
import model.Employee;
import model.PayStatement;
import model.ReportRow;
import model.Role;
import model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The five reports from the user story, with the role rules for each. */
public class ReportService {
    private final EmployeeDAO employeeDAO;
    private final PayrollDAO payrollDAO;

    public ReportService(EmployeeDAO employeeDAO, PayrollDAO payrollDAO) {
        this.employeeDAO = employeeDAO;
        this.payrollDAO = payrollDAO;
    }

    /** Pay statement history, most recent first. Employees can only see their own. */
    public List<PayStatement> payHistory(User user, int empId) throws SQLException {
        if (!user.isAdmin() && (user.getEmpId() == null || user.getEmpId() != empId)) {
            throw new AccessDeniedException("Access denied: employees can only view their own pay history.");
        }
        return payrollDAO.findByEmployee(empId);
    }

    /** Total pay for a month by job title (HR Admin only). */
    public List<ReportRow> totalPayByJobTitle(User user, YearMonth month) throws SQLException {
        AuthService.require(user, Role.HR_ADMIN);
        return payrollDAO.totalPayByJobTitle(month.getYear(), month.getMonthValue());
    }

    /** Total pay for a month by division (HR Admin only). */
    public List<ReportRow> totalPayByDivision(User user, YearMonth month) throws SQLException {
        AuthService.require(user, Role.HR_ADMIN);
        return payrollDAO.totalPayByDivision(month.getYear(), month.getMonthValue());
    }

    /** New hires within a date range (all employees). */
    public List<Employee> newHires(User user, LocalDate from, LocalDate to)
            throws SQLException, ValidationException {
        if (from == null || to == null || from.isAfter(to)) {
            throw new ValidationException("Start date must be on or before end date.");
        }
        return employeeDAO.findHiredBetween(from, to);
    }

    /** All employees grouped by job title (HR Admin only). */
    public Map<String, List<Employee>> employeesByJobTitle(User user) throws SQLException {
        AuthService.require(user, Role.HR_ADMIN);
        Map<String, List<Employee>> groups = new LinkedHashMap<>();
        for (Employee e : employeeDAO.findAllOrderedByJobTitle()) {
            String key = e.getJobTitle() == null ? "(no job title)" : e.getJobTitle();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
        }
        return groups;
    }
}
