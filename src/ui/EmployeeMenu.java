package ui;

import model.Employee;
import model.User;
import service.EmployeeService;
import service.ReportService;

/** Menu for a general employee: view own data and pay, and the new hires report. */
public class EmployeeMenu extends Menu {

    public EmployeeMenu(User user, InputHelper in, EmployeeService employeeService, ReportService reportService) {
        super(user, in, employeeService, reportService);
    }

    @Override
    protected String title() {
        return "EMPLOYEE MENU (" + user.getUsername() + ")";
    }

    @Override
    protected String[] options() {
        return new String[] {
            "1. View my information",
            "2. Search my record (name, DOB, SSN, empID)",
            "3. My pay statement history",
            "4. Report: new hires in a date range",
            "0. Log out"
        };
    }

    @Override
    protected boolean handle(String choice) throws Exception {
        switch (choice) {
            case "1":
                employeeService.getById(user, user.getEmpId())
                        .ifPresent(e -> Printer.employeeDetails(e, false));
                break;
            case "2":
                for (Employee e : searchScreen()) {
                    Printer.employeeDetails(e, false);
                }
                break;
            case "3":
                Printer.header("My Pay Statement History (most recent first)");
                Printer.payHistory(reportService.payHistory(user, user.getEmpId()));
                break;
            case "4":
                newHiresReport();
                break;
            case "0":
                return false;
            default:
                System.out.println("  Invalid option. Try again.");
        }
        return true;
    }
}
