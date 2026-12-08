package dao;

import model.PayStatement;
import model.ReportRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation of PayrollDAO. */
public class PayrollDAOImpl extends BaseDAO implements PayrollDAO {

    public PayrollDAOImpl(Connection conn) {
        super(conn);
    }

    @Override
    public List<PayStatement> findByEmployee(int empId) throws SQLException {
        List<PayStatement> list = new ArrayList<>();
        String sql = "SELECT payID, empID, pay_date, earnings, fed_tax, fed_med, fed_SS, state_tax, "
                + "retire_401k, health_care FROM payroll WHERE empID = ? ORDER BY pay_date DESC, payID DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, empId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PayStatement(rs.getInt("payID"), rs.getInt("empID"),
                            rs.getDate("pay_date").toLocalDate(), rs.getBigDecimal("earnings"),
                            rs.getBigDecimal("fed_tax"), rs.getBigDecimal("fed_med"),
                            rs.getBigDecimal("fed_SS"), rs.getBigDecimal("state_tax"),
                            rs.getBigDecimal("retire_401k"), rs.getBigDecimal("health_care")));
                }
            }
        }
        return list;
    }

    @Override
    public List<ReportRow> totalPayByJobTitle(int year, int month) throws SQLException {
        return monthlyTotals("SELECT jt.job_title AS label, COUNT(DISTINCT p.empID) AS n, SUM(p.earnings) AS total "
                + "FROM payroll p "
                + "JOIN employee_job_titles ejt ON ejt.empID = p.empID "
                + "JOIN job_titles jt ON jt.job_titleID = ejt.job_titleID "
                + "WHERE YEAR(p.pay_date) = ? AND MONTH(p.pay_date) = ? "
                + "GROUP BY jt.job_title ORDER BY jt.job_title", year, month);
    }

    @Override
    public List<ReportRow> totalPayByDivision(int year, int month) throws SQLException {
        return monthlyTotals("SELECT d.Name AS label, COUNT(DISTINCT p.empID) AS n, SUM(p.earnings) AS total "
                + "FROM payroll p "
                + "JOIN employee_division ed ON ed.empID = p.empID "
                + "JOIN division d ON d.divID = ed.divID "
                + "WHERE YEAR(p.pay_date) = ? AND MONTH(p.pay_date) = ? "
                + "GROUP BY d.Name ORDER BY d.Name", year, month);
    }

    private List<ReportRow> monthlyTotals(String sql, int year, int month) throws SQLException {
        List<ReportRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReportRow(rs.getString("label"), rs.getInt("n"), rs.getBigDecimal("total")));
                }
            }
        }
        return rows;
    }
}
