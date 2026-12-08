package ui;

import model.Employee;
import model.PayStatement;
import model.ReportRow;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Formats employees, pay statements and reports for the console. */
public final class Printer {
    private Printer() {
    }

    public static String money(BigDecimal amount) {
        return amount == null ? "-" : String.format("$%,.2f", amount);
    }

    public static void line() {
        System.out.println("----------------------------------------------------------------------------");
    }

    public static void header(String title) {
        System.out.println();
        line();
        System.out.println("  " + title);
        line();
    }

    public static void employeeList(List<Employee> list) {
        if (list.isEmpty()) {
            System.out.println("  No matching employees found.");
            return;
        }
        System.out.printf("  %-5s %-22s %-24s %-12s %s%n", "ID", "Name", "Job title", "Division", "SSN");
        for (Employee e : list) {
            System.out.println("  " + e.toSummary());
        }
        System.out.println("  " + list.size() + " employee(s) found.");
    }

    /** Full record. showFullSsn is true only for the HR Admin. */
    public static void employeeDetails(Employee e, boolean showFullSsn) {
        header("Employee " + e.getEmpId() + ": " + e.getFullName());
        System.out.println("  Email:            " + e.getEmail());
        System.out.println("  Job title:        " + e.getJobTitle());
        System.out.println("  Division:         " + e.getDivision());
        System.out.println("  Hire date:        " + e.getHireDate());
        System.out.println("  Salary:           " + money(e.getSalary()));
        System.out.println("  SSN:              " + (showFullSsn ? e.getSsn() : e.getMaskedSsn()));
        System.out.println("  Address:          " + e.getAddress());
        System.out.println("  Date of birth:    " + e.getDemographics().getDob());
        System.out.println("  Mobile phone:     " + e.getDemographics().getMobilePhone());
        System.out.println("  Emergency contact: " + e.getDemographics().getEmergencyContactName()
                + " (" + e.getDemographics().getEmergencyContactMobile() + ")");
    }

    public static void payHistory(List<PayStatement> list) {
        if (list.isEmpty()) {
            System.out.println("  No pay statements found.");
            return;
        }
        System.out.printf("  %-11s %10s %9s %8s %8s %9s %7s %8s %10s%n",
                "Pay date", "Gross", "Federal", "FedMed", "FedSS", "State", "401K", "Health", "Net pay");
        for (PayStatement p : list) {
            System.out.printf("  %-11s %10.2f %9.2f %8.2f %8.2f %9.2f %7.2f %8.2f %10.2f%n",
                    p.getPayDate(), p.getEarnings(), p.getFedTax(), p.getFedMed(), p.getFedSS(),
                    p.getStateTax(), p.getRetire401k(), p.getHealthCare(), p.getNetPay());
        }
    }

    public static void totals(String groupName, List<ReportRow> rows) {
        if (rows.isEmpty()) {
            System.out.println("  No payroll records for that month.");
            return;
        }
        System.out.printf("  %-26s %10s %16s%n", groupName, "Employees", "Total pay");
        BigDecimal grand = BigDecimal.ZERO;
        for (ReportRow r : rows) {
            System.out.printf("  %-26s %10d %16s%n", r.getLabel(), r.getEmployeeCount(), money(r.getTotal()));
            grand = grand.add(r.getTotal());
        }
        System.out.printf("  %-26s %10s %16s%n", "TOTAL", "", money(grand));
    }

    public static void groupedByJobTitle(Map<String, List<Employee>> groups) {
        for (Map.Entry<String, List<Employee>> g : groups.entrySet()) {
            System.out.println("\n  " + g.getKey().toUpperCase() + " (" + g.getValue().size() + ")");
            for (Employee e : g.getValue()) {
                System.out.printf("    %-5d %-22s %-12s %s%n", e.getEmpId(), e.getFullName(),
                        e.getDivision(), e.getEmail());
            }
        }
    }

    public static void newHires(List<Employee> list) {
        if (list.isEmpty()) {
            System.out.println("  No employees were hired in that date range.");
            return;
        }
        System.out.printf("  %-5s %-22s %-12s %-24s %s%n", "ID", "Name", "Hire date", "Job title", "Division");
        for (Employee e : list) {
            System.out.printf("  %-5d %-22s %-12s %-24s %s%n", e.getEmpId(), e.getFullName(),
                    e.getHireDate(), e.getJobTitle(), e.getDivision());
        }
        System.out.println("  " + list.size() + " new hire(s).");
    }
}
