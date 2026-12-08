# Employee Management System

> **Class project:** built by Team 21 for CSC 3350 Software Development at Georgia State University, Fall 2026. This is a school assignment, not a production system. All employee data in it is fictional.

A role-based employee management system for the fictional "Company Z," built in Java with MySQL by a team of five for our Software Development course at Georgia State University (Fall 2026).

## What it does

**HR Admin**
- Search employees by name, date of birth, SSN, or employee ID
- Add, update, and delete employees
- Give a percentage raise to everyone within a salary range, with a preview first
- Run reports: pay history, total monthly pay by job title and by division, new hires in a date range, and all employees grouped by job title

**General employee**
- View only their own record and pay history

## How it works

- **Login:** passwords are stored as SHA-256 hashes with a per-user salt, never in plain text. Accounts lock after 3 failed attempts.
- **Role checks:** every action checks the user's role, and blocked actions raise an `AccessDeniedException`.
- **Validation:** checks SSN, email, phone, zip, and state formats, and rejects duplicate SSNs and emails before anything is saved.
- **Transactions:** adding, updating, or deleting an employee touches several tables at once. Each runs as one transaction, so it saves completely or not at all.
- **SQL safety:** every query uses `PreparedStatement` parameters to prevent SQL injection.

## Project structure

```
src/
  app/        Main entry point and login loop
  ui/         Text menus for HR Admin and employees
  service/    Business rules: auth, validation, employees, reports
  dao/        Database access (JDBC), with shared transaction handling
  model/      Employee, User, Address, PayStatement, and related classes
  config/     Database connection (reads db.properties)
  exception/  AccessDeniedException, ValidationException
test/
  SystemTests.java   26 automated pass/fail test cases
```

## Running it

1. Create a MySQL database named `employeeData` and load the setup script.
2. Create a `db.properties` file in the project root:
   ```
   url=jdbc:mysql://localhost:3306/employeeData
   user=YOUR_USER
   password=YOUR_PASSWORD
   ```
3. Compile and run with the MySQL Connector/J driver:
   ```
   javac -d out $(find src -name "*.java")
   java -cp out:lib/mysql-connector-j-9.1.0.jar app.Main
   ```
4. Run the tests:
   ```
   javac -d out -cp out test/SystemTests.java
   java -cp out:lib/mysql-connector-j-9.1.0.jar SystemTests
   ```

## Team

- **Adeoluwa Olateru-Olagbegi:** integrated the full program; built login, add employee, and delete employee
- **Jadesola:** database setup script and design document
- **Travis:** update employee feature and its test cases
- **Brian:** employee search and its test cases
- **Mololuwa:** salary raise, payroll reports, and automated tests
