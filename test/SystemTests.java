import config.DBConnection;
import dao.EmployeeDAO;
import dao.EmployeeDAOImpl;
import dao.PayrollDAOImpl;
import dao.UserDAOImpl;
import exception.AccessDeniedException;
import exception.ValidationException;
import model.Address;
import model.Demographics;
import model.Employee;
import model.PayStatement;
import model.ReportRow;
import model.Role;
import model.SearchType;
import model.User;
import service.AuthService;
import service.EmployeeService;
import service.ReportService;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Automated pass/fail test cases for the Employee Management System (TC-1.1 to TC-10.2).
 * Before every test the database is reset from sql/employeeData_setup.sql so tests are isolated.
 * Run: java -cp out:lib/mysql-connector-j-9.1.0.jar SystemTests
 */
public class SystemTests {
    private static int passed = 0;
    private static int failed = 0;

    private static Connection conn;
    private static EmployeeDAO employeeDAO;
    private static EmployeeService employees;
    private static ReportService reports;
    private static AuthService auth;
    private static final User ADMIN = new User(1, "hradmin", Role.HR_ADMIN, null);
    private static final User SNOOPY = new User(2, "snoopy", Role.EMPLOYEE, 1);

    interface TestBody {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        conn = DBConnection.get();
        employeeDAO = new EmployeeDAOImpl(conn);
        employees = new EmployeeService(employeeDAO);
        reports = new ReportService(employeeDAO, new PayrollDAOImpl(conn));
        auth = new AuthService(new UserDAOImpl(conn));

        // PT-1 Logon and authorization
        test("TC-1.1 HR Admin logs on with correct password", () -> {
            check(auth.login("hradmin", "Admin123!").map(User::isAdmin).orElse(false), "admin logged on");
        });
        test("TC-1.2 Wrong password is refused; 3 failures lock the account", () -> {
            check(!auth.login("linus", "bad1").isPresent(), "1st refused");
            auth.login("linus", "bad2");
            auth.login("linus", "bad3");
            check(!auth.login("linus", "Pass123!").isPresent(), "locked even with right password");
        });
        test("TC-1.3 General employee cannot delete (AccessDeniedException)", () -> {
            expectThrows(AccessDeniedException.class, () -> employees.deleteEmployee(SNOOPY, 2));
            check(employeeDAO.findById(2).isPresent(), "employee 2 still exists");
        });

        // PT-2 Search
        test("TC-2.1 Admin search by name 'Char' finds Charlie Brown", () -> {
            List<Employee> r = employees.search(ADMIN, SearchType.NAME, "Char");
            check(r.size() == 1 && r.get(0).getEmpId() == 2, "one match, empID 2");
        });
        test("TC-2.2 Admin search by DOB, SSN and empID", () -> {
            check(employees.search(ADMIN, SearchType.DOB, "1990-01-15").get(0).getEmpId() == 1, "DOB -> 1");
            check(employees.search(ADMIN, SearchType.SSN, "111-33-1111").get(0).getEmpId() == 3, "SSN -> 3");
            check(employees.search(ADMIN, SearchType.EMP_ID, "4").get(0).getEmpId() == 4, "empID -> 4");
        });
        test("TC-2.3 Invalid DOB format is rejected", () -> {
            expectThrows(ValidationException.class, () -> employees.search(ADMIN, SearchType.DOB, "01/15/1990"));
        });
        test("TC-2.4 General employee search only returns their own record", () -> {
            check(employees.search(SNOOPY, SearchType.NAME, "Charlie").isEmpty(), "cannot see Charlie");
            check(employees.search(SNOOPY, SearchType.EMP_ID, "1").size() == 1, "can see self");
        });

        // PT-3 Update employee
        test("TC-3.1 Update fields in employees, addresses and demographics", () -> {
            Employee e = employeeDAO.findById(2).get();
            e.setEmail("cbrown@companyz.com");
            e.getAddress().setStreet("25 Main St");
            e.getDemographics().setMobilePhone("404-555-0202");
            check(employees.updateEmployee(ADMIN, e), "update returned true");
            Employee after = employeeDAO.findById(2).get();
            check("cbrown@companyz.com".equals(after.getEmail()), "email saved");
            check("25 Main St".equals(after.getAddress().getStreet()), "street saved");
            check("404-555-0202".equals(after.getDemographics().getMobilePhone()), "phone saved");
            check("Brown".equals(after.getLastName()), "other fields unchanged");
        });
        test("TC-3.2 Invalid email, SSN and salary are all rejected; nothing saved", () -> {
            Employee e = employeeDAO.findById(3).get();
            e.setEmail("lucy.example.com");
            e.setSsn("11133111");
            e.setSalary(new BigDecimal("-500"));
            ValidationException ex = expectThrows(ValidationException.class, () -> employees.updateEmployee(ADMIN, e));
            check(ex.getErrors().size() >= 3, "three errors listed");
            check("Lucy@example.com".equals(employeeDAO.findById(3).get().getEmail()), "row unchanged");
        });
        test("TC-3.3 Duplicate SSN is rejected", () -> {
            Employee e = employeeDAO.findById(5).get();
            e.setSsn("111-11-1111");
            expectThrows(ValidationException.class, () -> employees.updateEmployee(ADMIN, e));
            check("111-55-1111".equals(employeeDAO.findById(5).get().getSsn()), "SSN unchanged");
        });

        // PT-4 Delete employee
        test("TC-4.1 Delete employee 6 removes every related row", () -> {
            check(employees.deleteEmployee(ADMIN, 6), "delete returned true");
            for (String t : new String[] {"employees", "payroll", "addresses", "demographics",
                    "employee_job_titles", "employee_division", "users"}) {
                check(count("SELECT COUNT(*) FROM " + t + " WHERE empID = 6") == 0, "no rows in " + t);
            }
            check(count("SELECT COUNT(*) FROM employees") == 5, "5 employees left");
        });
        test("TC-4.2 Delete empID 999 is no match; nothing deleted", () -> {
            check(!employees.getById(ADMIN, 999).isPresent(), "no match");
            check(!employees.deleteEmployee(ADMIN, 999), "delete returned false");
            check(count("SELECT COUNT(*) FROM employees") == 6, "still 6 employees");
        });

        // PT-5 Salary increase for a range
        test("TC-5.1 3.2% raise for salaries 40,000 to 50,000", () -> {
            int n = employees.applySalaryIncrease(ADMIN, new BigDecimal("3.2"),
                    new BigDecimal("40000"), new BigDecimal("50000"));
            check(n == 3, "3 rows updated");
            checkSalary(1, "46440.00");
            checkSalary(2, "49536.00");
            checkSalary(5, "44376.00");
            checkSalary(3, "55000.00");
            checkSalary(4, "98000.00");
            checkSalary(6, "33000.00");
        });
        test("TC-5.2 Range is inclusive at both ends (33,000 to 45,000, 5%)", () -> {
            int n = employees.applySalaryIncrease(ADMIN, new BigDecimal("5"),
                    new BigDecimal("33000"), new BigDecimal("45000"));
            check(n == 3, "3 rows updated (empID 1, 5, 6)");
            checkSalary(6, "34650.00");
            checkSalary(1, "47250.00");
            checkSalary(2, "48000.00");
        });
        test("TC-5.3 Invalid percent or range is rejected; no salary changes", () -> {
            expectThrows(ValidationException.class, () -> employees.applySalaryIncrease(ADMIN,
                    new BigDecimal("-5"), new BigDecimal("0"), new BigDecimal("50000")));
            expectThrows(ValidationException.class, () -> employees.applySalaryIncrease(ADMIN,
                    new BigDecimal("5"), new BigDecimal("60000"), new BigDecimal("50000")));
            checkSalary(1, "45000.00");
        });

        // PT-6 Add new employee
        test("TC-6.1 New employee gets the next AUTO_INCREMENT empID (7)", () -> {
            int id = employees.addEmployee(ADMIN, sampleNewEmployee());
            check(id == 7, "empID 7 generated");
            Employee e = employeeDAO.findById(7).get();
            check("software engineer".equals(e.getJobTitle()), "job title saved");
            check("Systems".equals(e.getDivision()), "division saved");
            check("Atlanta".equals(e.getAddress().getCity()), "address saved");
        });
        test("TC-6.2 Missing name and bad zip are rejected; no row added", () -> {
            Employee e = sampleNewEmployee();
            e.setFirstName("");
            e.getAddress().setZip("3030");
            expectThrows(ValidationException.class, () -> employees.addEmployee(ADMIN, e));
            check(count("SELECT COUNT(*) FROM employees") == 6, "still 6 employees");
        });

        // PT-7 Pay statement history
        test("TC-7.1 Snoopy's pay history is sorted most recent first", () -> {
            List<PayStatement> p = reports.payHistory(SNOOPY, 1);
            check(p.size() == 4, "4 statements");
            check(p.get(0).getPayDate().equals(LocalDate.of(2025, 2, 28)), "first is 2025-02-28");
            check(p.get(3).getPayDate().equals(LocalDate.of(2024, 11, 30)), "last is 2024-11-30");
        });
        test("TC-7.2 Employee cannot see another employee's pay", () -> {
            expectThrows(AccessDeniedException.class, () -> reports.payHistory(SNOOPY, 2));
        });

        // PT-8 Total pay for a month by job title / division
        test("TC-8.1 Total pay for 2025-01 by job title", () -> {
            List<ReportRow> rows = reports.totalPayByJobTitle(ADMIN, YearMonth.of(2025, 1));
            check(rows.size() == 6, "6 job titles");
            check(total(rows).compareTo(new BigDecimal("6192.31")) == 0, "grand total 6,192.31");
        });
        test("TC-8.2 Total pay for 2025-01 by division", () -> {
            List<ReportRow> rows = reports.totalPayByDivision(ADMIN, YearMonth.of(2025, 1));
            check(find(rows, "C-Suite").compareTo(new BigDecimal("1923.07")) == 0, "C-Suite 1,923.07");
            check(find(rows, "Systems").compareTo(new BigDecimal("1750.00")) == 0, "Systems 1,750.00");
            check(find(rows, "Marketing").compareTo(new BigDecimal("2519.24")) == 0, "Marketing 2,519.24");
        });
        test("TC-8.3 Employee cannot run the monthly pay reports", () -> {
            expectThrows(AccessDeniedException.class, () -> reports.totalPayByDivision(SNOOPY, YearMonth.of(2025, 1)));
        });

        // PT-9 New hires in a date range
        test("TC-9.1 New hires July 2022 are Charlie Brown and Lucy Doctor", () -> {
            List<Employee> r = reports.newHires(SNOOPY, LocalDate.of(2022, 7, 1), LocalDate.of(2022, 7, 31));
            check(r.size() == 2 && r.get(0).getEmpId() == 2 && r.get(1).getEmpId() == 3, "empIDs 2 and 3");
        });
        test("TC-9.2 Start date after end date is rejected", () -> {
            expectThrows(ValidationException.class,
                    () -> reports.newHires(ADMIN, LocalDate.of(2023, 1, 1), LocalDate.of(2022, 1, 1)));
        });

        // PT-10 Employees grouped by job title
        test("TC-10.1 All 6 employees grouped under 6 job titles", () -> {
            Map<String, List<Employee>> g = reports.employeesByJobTitle(ADMIN);
            int total = 0;
            for (List<Employee> list : g.values()) {
                total += list.size();
            }
            check(g.size() == 6 && total == 6, "6 groups, 6 employees");
            check(g.get("software architect").get(0).getEmpId() == 5, "Linus under software architect");
        });
        test("TC-10.2 Employee cannot run the grouped report", () -> {
            expectThrows(AccessDeniedException.class, () -> reports.employeesByJobTitle(SNOOPY));
        });

        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed, " + (passed + failed) + " total");
        DBConnection.close();
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ----- test helpers -----

    private static void test(String name, TestBody body) {
        try {
            resetDatabase();
            body.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + t.getMessage());
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) {
            throw new AssertionError("expected: " + what);
        }
    }

    private static <T extends Throwable> T expectThrows(Class<T> type, TestBody body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return type.cast(t);
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    private static void checkSalary(int empId, String expected) throws SQLException {
        BigDecimal actual = employeeDAO.findById(empId).get().getSalary();
        check(actual.compareTo(new BigDecimal(expected)) == 0,
                "empID " + empId + " salary " + expected + " (was " + actual + ")");
    }

    private static BigDecimal total(List<ReportRow> rows) {
        BigDecimal t = BigDecimal.ZERO;
        for (ReportRow r : rows) {
            t = t.add(r.getTotal());
        }
        return t;
    }

    private static BigDecimal find(List<ReportRow> rows, String label) {
        for (ReportRow r : rows) {
            if (r.getLabel().equals(label)) {
                return r.getTotal();
            }
        }
        return BigDecimal.ZERO;
    }

    private static int count(String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static Employee sampleNewEmployee() {
        Employee e = new Employee();
        e.setFirstName("Ada");
        e.setLastName("Obi");
        e.setEmail("ada.obi@companyz.com");
        e.setHireDate(LocalDate.of(2026, 11, 1));
        e.setSalary(new BigDecimal("61000.00"));
        e.setSsn("222-33-4444");
        e.setJobTitleId(102);
        e.setDivisionId(1);
        e.setAddress(new Address("12 Peach St", "Atlanta", "GA", "30309"));
        e.setDemographics(new Demographics(LocalDate.of(1995, 4, 12), "404-555-0199", "Ngozi Obi", "404-555-0198"));
        return e;
    }

    /** Re-runs sql/employeeData_setup.sql so every test starts from the same data. */
    private static void resetDatabase() throws Exception {
        String script = new String(Files.readAllBytes(Paths.get("sql", "employeeData_setup.sql")),
                StandardCharsets.UTF_8);
        script = script.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("--[^\\n]*", "");
        try (Statement st = conn.createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.trim().isEmpty()) {
                    st.execute(sql);
                }
            }
        }
    }
}
