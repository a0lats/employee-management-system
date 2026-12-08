package app;

import config.DBConnection;
import dao.EmployeeDAO;
import dao.EmployeeDAOImpl;
import dao.PayrollDAOImpl;
import dao.UserDAOImpl;
import model.User;
import service.AuthService;
import service.EmployeeService;
import service.ReportService;
import ui.AdminMenu;
import ui.EmployeeMenu;
import ui.InputHelper;
import ui.Menu;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Scanner;

/** Company Z Employee Management System: entry point. */
public class Main {
    public static void main(String[] args) {
        System.out.println("=== Company Z Employee Management System ===");
        InputHelper in = new InputHelper(new Scanner(System.in));
        try {
            Connection conn = DBConnection.get();
            EmployeeDAO employeeDAO = new EmployeeDAOImpl(conn);
            AuthService auth = new AuthService(new UserDAOImpl(conn));
            EmployeeService employeeService = new EmployeeService(employeeDAO);
            ReportService reportService = new ReportService(employeeDAO, new PayrollDAOImpl(conn));

            while (true) {
                System.out.println("\nLOG ON (leave username blank to exit)");
                String username = in.readLine("Username: ");
                if (username.isEmpty()) {
                    break;
                }
                String password = in.readLine("Password: ");
                Optional<User> user = auth.login(username, password);
                System.out.println(auth.getLastMessage());
                if (!user.isPresent()) {
                    continue;
                }
                Menu menu = user.get().isAdmin()
                        ? new AdminMenu(user.get(), in, employeeService, reportService)
                        : new EmployeeMenu(user.get(), in, employeeService, reportService);
                menu.run();
            }
        } catch (SQLException e) {
            System.out.println("Could not connect to the database: " + e.getMessage());
        } catch (InputHelper.EndOfInputException e) {
            System.out.println();
        } finally {
            DBConnection.close();
        }
        System.out.println("Goodbye.");
    }
}
