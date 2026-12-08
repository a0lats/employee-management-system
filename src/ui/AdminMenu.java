package ui;

import exception.ValidationException;
import model.Employee;
import model.User;
import service.EmployeeService;
import service.ReportService;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Menu for the HR Admin: full create, read, update and delete, salary raises and all reports. */
public class AdminMenu extends Menu {
    private final EmployeeForm form;

    public AdminMenu(User user, InputHelper in, EmployeeService employeeService, ReportService reportService) {
        super(user, in, employeeService, reportService);
        this.form = new EmployeeForm(in);
    }

    @Override
    protected String title() {
        return "HR ADMIN MENU (" + user.getUsername() + ")";
    }

    @Override
    protected String[] options() {
        return new String[] {
            "1. Search employees (name, DOB, SSN, empID) to view or edit",
            "2. Add new employee",
            "3. Update employee",
            "4. Delete employee",
            "5. Increase salaries by % for a salary range",
            "6. Report: pay statement history for an employee",
            "7. Report: total pay for a month by job title",
            "8. Report: total pay for a month by division",
            "9. Report: new hires in a date range",
            "10. Report: all employees grouped by job title",
            "0. Log out"
        };
    }

    @Override
    protected boolean handle(String choice) throws Exception {
        switch (choice) {
            case "1": searchAndSelect(); break;
            case "2": addEmployee(); break;
            case "3": updateEmployee(in.readPositiveInt("Enter empID to update: ")); break;
            case "4": deleteEmployee(); break;
            case "5": increaseSalaries(); break;
            case "6": payHistory(); break;
            case "7":
                Printer.header("Report: Total Pay by Job Title");
                YearMonth m1 = in.readYearMonth("Month (YYYY-MM): ");
                Printer.totals("Job title", reportService.totalPayByJobTitle(user, m1));
                break;
            case "8":
                Printer.header("Report: Total Pay by Division");
                YearMonth m2 = in.readYearMonth("Month (YYYY-MM): ");
                Printer.totals("Division", reportService.totalPayByDivision(user, m2));
                break;
            case "9": newHiresReport(); break;
            case "10":
                Printer.header("Report: Employees Grouped by Job Title");
                Printer.groupedByJobTitle(reportService.employeesByJobTitle(user));
                break;
            case "0": return false;
            default: System.out.println("  Invalid option. Try again.");
        }
        return true;
    }

    private void searchAndSelect() throws Exception {
        List<Employee> results = searchScreen();
        if (results.isEmpty()) {
            return;
        }
        String id = in.readLine("Enter an empID from the list to open it (or Enter to go back): ");
        if (id.isEmpty()) {
            return;
        }
        Employee chosen = null;
        for (Employee e : results) {
            if (String.valueOf(e.getEmpId()).equals(id)) {
                chosen = e;
            }
        }
        if (chosen == null) {
            System.out.println("  That empID is not in the search results.");
            return;
        }
        Printer.employeeDetails(chosen, true);
        String action = in.readLine("E = edit, D = delete, Enter = back: ");
        if (action.equalsIgnoreCase("e")) {
            updateEmployee(chosen.getEmpId());
        } else if (action.equalsIgnoreCase("d")) {
            confirmAndDelete(chosen);
        }
    }

    private void addEmployee() throws Exception {
        Printer.header("Add New Employee (empID is generated automatically)");
        Employee e = new Employee();
        form.fill(e, employeeService.getJobTitles(), employeeService.getDivisions());
        int newId = employeeService.addEmployee(user, e);
        System.out.println("  Employee added successfully. New empID = " + newId);
    }

    private void updateEmployee(int empId) throws Exception {
        Optional<Employee> found = employeeService.getById(user, empId);
        if (!found.isPresent()) {
            System.out.println("  No match for employee " + empId + ".");
            return;
        }
        Employee original = found.get();
        Printer.header("Update Employee " + empId + " (press Enter to keep a value)");
        Employee edited = original.copy();
        form.fill(edited, employeeService.getJobTitles(), employeeService.getDivisions());
        employeeService.validate(edited);   // list every error before asking to save
        if (!in.readYesNo("Save changes?")) {
            System.out.println("  Update cancelled. No changes made.");
            return;
        }
        employeeService.updateEmployee(user, edited);
        System.out.println("  Employee " + empId + " updated successfully.");
        employeeService.getById(user, empId).ifPresent(e -> Printer.employeeDetails(e, true));
    }

    private void deleteEmployee() throws Exception {
        Printer.header("Delete Employee");
        int empId = in.readPositiveInt("Enter empID to delete: ");
        Optional<Employee> found = employeeService.getById(user, empId);
        if (!found.isPresent()) {
            System.out.println("  No match for employee " + empId + ".");
            return;
        }
        confirmAndDelete(found.get());
    }

    private void confirmAndDelete(Employee e) throws Exception {
        System.out.println("  " + e.getEmpId() + " " + e.getFullName() + ", " + e.getJobTitle() + ", " + e.getDivision());
        if (!in.readYesNo("Delete this employee and all related records?")) {
            System.out.println("  Delete cancelled.");
            return;
        }
        if (employeeService.deleteEmployee(user, e.getEmpId())) {
            System.out.println("  Employee " + e.getEmpId() + " deleted.");
        } else {
            System.out.println("  No match for employee " + e.getEmpId() + ".");
        }
    }

    private void increaseSalaries() throws Exception {
        Printer.header("Increase Salaries by Percentage for a Salary Range");
        BigDecimal percent = in.readDecimal("Percent increase (e.g. 3.2): ");
        BigDecimal min = in.readDecimal("Minimum salary in range: ");
        BigDecimal max = in.readDecimal("Maximum salary in range: ");
        List<Employee> affected = employeeService.previewRaise(user, percent, min, max);
        if (affected.isEmpty()) {
            System.out.println("  No employees have a salary in that range. No updates made.");
            return;
        }
        System.out.printf("  %-5s %-22s %14s %14s%n", "ID", "Name", "Current", "New");
        BigDecimal factor = BigDecimal.ONE.add(percent.divide(new BigDecimal("100")));
        for (Employee e : affected) {
            BigDecimal newSalary = e.getSalary().multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP);
            System.out.printf("  %-5d %-22s %14s %14s%n", e.getEmpId(), e.getFullName(),
                    Printer.money(e.getSalary()), Printer.money(newSalary));
        }
        if (!in.readYesNo("Apply a " + percent.toPlainString() + "% increase to " + affected.size() + " employee(s)?")) {
            System.out.println("  Increase cancelled. No changes made.");
            return;
        }
        int updated = employeeService.applySalaryIncrease(user, percent, min, max);
        System.out.println("  " + updated + " salaries updated.");
    }

    private void payHistory() throws Exception {
        Printer.header("Report: Pay Statement History");
        int empId = in.readPositiveInt("Enter empID: ");
        Optional<Employee> e = employeeService.getById(user, empId);
        if (!e.isPresent()) {
            throw new ValidationException("No match for employee " + empId + ".");
        }
        System.out.println("  " + e.get().getFullName() + " (most recent first)");
        Printer.payHistory(reportService.payHistory(user, empId));
    }
}
