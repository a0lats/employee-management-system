package dao;

import model.PayStatement;
import model.ReportRow;

import java.sql.SQLException;
import java.util.List;

/** Database operations on payroll data. */
public interface PayrollDAO {
    /** Pay statements for one employee, most recent pay date first. */
    List<PayStatement> findByEmployee(int empId) throws SQLException;

    /** Total earnings paid in one month, grouped by job title. */
    List<ReportRow> totalPayByJobTitle(int year, int month) throws SQLException;

    /** Total earnings paid in one month, grouped by division. */
    List<ReportRow> totalPayByDivision(int year, int month) throws SQLException;
}
