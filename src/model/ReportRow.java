package model;

import java.math.BigDecimal;

/** One line of a summary report: a group name, how many employees, and a total amount. */
public class ReportRow {
    private final String label;
    private final int employeeCount;
    private final BigDecimal total;

    public ReportRow(String label, int employeeCount, BigDecimal total) {
        this.label = label;
        this.employeeCount = employeeCount;
        this.total = total;
    }

    public String getLabel() { return label; }
    public int getEmployeeCount() { return employeeCount; }
    public BigDecimal getTotal() { return total; }
}
