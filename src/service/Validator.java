package service;

import model.Address;
import model.Demographics;
import model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Business rules for employee data and other user input. */
public final class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern SSN = Pattern.compile("^\\d{3}-\\d{2}-\\d{4}$");
    private static final Pattern ZIP = Pattern.compile("^\\d{5}$");
    private static final Pattern PHONE = Pattern.compile("^\\d{3}-\\d{3}-\\d{4}$");
    private static final Pattern STATE = Pattern.compile("^[A-Z]{2}$");

    private Validator() {
    }

    /** Returns every problem with the employee's data. An empty list means the data is valid. */
    public static List<String> validateEmployee(Employee e) {
        List<String> errors = new ArrayList<>();
        requireText(errors, "First name", e.getFirstName(), 65);
        requireText(errors, "Last name", e.getLastName(), 65);
        if (isBlank(e.getEmail()) || !EMAIL.matcher(e.getEmail()).matches() || e.getEmail().length() > 65) {
            errors.add("Email must look like name@domain.com.");
        }
        if (isBlank(e.getSsn()) || !SSN.matcher(e.getSsn()).matches()) {
            errors.add("SSN must be in the format ###-##-####.");
        }
        if (e.getSalary() == null || e.getSalary().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Salary must be greater than 0.");
        } else if (e.getSalary().scale() > 2) {
            errors.add("Salary can have at most 2 decimal places.");
        }
        if (e.getHireDate() == null) {
            errors.add("Hire date is required (YYYY-MM-DD).");
        } else if (e.getHireDate().isAfter(LocalDate.now().plusYears(1))) {
            errors.add("Hire date cannot be more than a year in the future.");
        }
        if (e.getJobTitleId() <= 0) {
            errors.add("A job title must be chosen.");
        }

        Address a = e.getAddress();
        if (a == null) {
            errors.add("Address is required.");
        } else {
            requireText(errors, "Street", a.getStreet(), 100);
            requireText(errors, "City", a.getCity(), 65);
            if (isBlank(a.getState()) || !STATE.matcher(a.getState()).matches()) {
                errors.add("State must be a 2-letter abbreviation such as GA.");
            }
            if (isBlank(a.getZip()) || !ZIP.matcher(a.getZip()).matches()) {
                errors.add("Zip code must be 5 digits.");
            }
        }

        Demographics d = e.getDemographics();
        if (d == null || d.getDob() == null) {
            errors.add("Date of birth is required (YYYY-MM-DD).");
        } else if (e.getHireDate() != null && !d.getDob().isBefore(e.getHireDate())) {
            errors.add("Date of birth must be before the hire date.");
        }
        if (d != null) {
            checkPhone(errors, "Mobile phone", d.getMobilePhone());
            checkPhone(errors, "Emergency contact mobile", d.getEmergencyContactMobile());
        }
        return errors;
    }

    /** Checks the inputs for a salary increase. */
    public static List<String> validateRaise(BigDecimal percent, BigDecimal min, BigDecimal max) {
        List<String> errors = new ArrayList<>();
        if (percent == null || percent.compareTo(BigDecimal.ZERO) <= 0
                || percent.compareTo(new BigDecimal("100")) > 0) {
            errors.add("Percent must be greater than 0 and at most 100.");
        }
        if (min == null || min.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Minimum salary must be 0 or more.");
        }
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Maximum salary must be greater than 0.");
        }
        if (min != null && max != null && min.compareTo(max) > 0) {
            errors.add("Minimum salary cannot be greater than maximum salary.");
        }
        return errors;
    }

    private static void requireText(List<String> errors, String field, String value, int maxLength) {
        if (isBlank(value)) {
            errors.add(field + " is required.");
        } else if (value.length() > maxLength) {
            errors.add(field + " must be at most " + maxLength + " characters.");
        }
    }

    private static void checkPhone(List<String> errors, String field, String value) {
        if (!isBlank(value) && !PHONE.matcher(value).matches()) {
            errors.add(field + " must be in the format ###-###-####.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
