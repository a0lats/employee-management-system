package ui;

import exception.AccessDeniedException;
import exception.ValidationException;
import model.Employee;
import model.SearchType;
import model.User;
import service.EmployeeService;
import service.ReportService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Abstract menu shared by both roles: shows options, reads a choice and runs it.
 * Subclasses supply their own options and actions.
 */
public abstract class Menu {
    protected final User user;
    protected final InputHelper in;
    protected final EmployeeService employeeService;
    protected final ReportService reportService;

    protected Menu(User user, InputHelper in, EmployeeService employeeService, ReportService reportService) {
        this.user = user;
        this.in = in;
        this.employeeService = employeeService;
        this.reportService = reportService;
    }

    protected abstract String title();

    protected abstract String[] options();

    /** Runs one option. Returns false when the user chooses to log out. */
    protected abstract boolean handle(String choice) throws Exception;

    public final void run() {
        boolean running = true;
        while (running) {
            Printer.header(title());
            for (String option : options()) {
                System.out.println("  " + option);
            }
            String choice = in.readLine("Choose an option: ");
            try {
                running = handle(choice);
            } catch (ValidationException e) {
                System.out.println("  Please fix the following:");
                for (String err : e.getErrors()) {
                    System.out.println("   - " + err);
                }
            } catch (AccessDeniedException e) {
                System.out.println("  " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("  Database error: " + e.getMessage());
            } catch (InputHelper.EndOfInputException e) {
                throw e;
            } catch (Exception e) {
                System.out.println("  Unexpected error: " + e.getMessage());
            }
        }
        System.out.println("Logged out.");
    }

    /** Shared search screen: asks for the search type and value, then prints the matches. */
    protected List<Employee> searchScreen() throws SQLException, ValidationException {
        Printer.header("Search Employee");
        System.out.println("  1. Name   2. Date of birth (YYYY-MM-DD)   3. SSN (###-##-####)   4. Employee ID");
        String t = in.readLine("Search by: ");
        SearchType type;
        switch (t) {
            case "1": type = SearchType.NAME; break;
            case "2": type = SearchType.DOB; break;
            case "3": type = SearchType.SSN; break;
            case "4": type = SearchType.EMP_ID; break;
            default:
                throw new ValidationException("Choose 1, 2, 3 or 4.");
        }
        String value = in.readLine("Enter search value: ");
        List<Employee> results = employeeService.search(user, type, value);
        Printer.employeeList(results);
        return results;
    }

    protected void newHiresReport() throws SQLException, ValidationException {
        Printer.header("Report: New Hires in a Date Range");
        LocalDate from = in.readDate("Start date (YYYY-MM-DD): ");
        LocalDate to = in.readDate("End date (YYYY-MM-DD): ");
        Printer.newHires(reportService.newHires(user, from, to));
    }
}
