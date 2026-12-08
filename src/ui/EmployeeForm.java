package ui;

import model.Address;
import model.Demographics;
import model.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

/** Prompts for every employee field, used by both Add and Update. */
public class EmployeeForm {
    private final InputHelper in;

    public EmployeeForm(InputHelper in) {
        this.in = in;
    }

    /**
     * Fills the given employee from keyboard input. For an update, the current value is shown
     * and Enter keeps it. Values are checked later by Validator, which lists every problem.
     */
    public void fill(Employee e, Map<Integer, String> jobTitles, Map<Integer, String> divisions) {
        e.setFirstName(in.readWithDefault("First name", e.getFirstName()));
        e.setLastName(in.readWithDefault("Last name", e.getLastName()));
        e.setEmail(in.readWithDefault("Email", e.getEmail()));
        e.setHireDate(parseDate(in.readWithDefault("Hire date (YYYY-MM-DD)", str(e.getHireDate()))));
        e.setSalary(parseMoney(in.readWithDefault("Salary", e.getSalary() == null ? null : e.getSalary().toPlainString())));
        e.setSsn(in.readWithDefault("SSN (###-##-####)", e.getSsn()));

        System.out.println("  Job titles: " + list(jobTitles));
        e.setJobTitleId(parseInt(in.readWithDefault("Job title ID", e.getJobTitleId() == 0 ? null : String.valueOf(e.getJobTitleId()))));
        System.out.println("  Divisions: " + list(divisions));
        String div = in.readWithDefault("Division ID", e.getEmpId() == 0 ? null : String.valueOf(e.getDivisionId()));
        e.setDivisionId(div == null ? -1 : parseInt(div));   // -1 = not chosen

        Address a = e.getAddress() == null ? new Address() : e.getAddress();
        a.setStreet(in.readWithDefault("Street", a.getStreet()));
        a.setCity(in.readWithDefault("City", a.getCity()));
        String state = in.readWithDefault("State (2 letters)", a.getState());
        a.setState(state == null ? null : state.toUpperCase());
        a.setZip(in.readWithDefault("Zip", a.getZip()));
        e.setAddress(a);

        Demographics d = e.getDemographics() == null ? new Demographics() : e.getDemographics();
        d.setDob(parseDate(in.readWithDefault("Date of birth (YYYY-MM-DD)", str(d.getDob()))));
        d.setMobilePhone(in.readWithDefault("Mobile phone (###-###-####)", d.getMobilePhone()));
        d.setEmergencyContactName(in.readWithDefault("Emergency contact name", d.getEmergencyContactName()));
        d.setEmergencyContactMobile(in.readWithDefault("Emergency contact mobile", d.getEmergencyContactMobile()));
        e.setDemographics(d);
    }

    private static String list(Map<Integer, String> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, String> en : map.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(en.getKey()).append("=").append(en.getValue());
        }
        return sb.toString();
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static LocalDate parseDate(String s) {
        try {
            return s == null ? null : LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;   // Validator reports the error
        }
    }

    private static BigDecimal parseMoney(String s) {
        try {
            return s == null ? null : new BigDecimal(s.replace(",", "").replace("$", ""));
        } catch (NumberFormatException e) {
            return null;   // Validator reports the error
        }
    }

    private static int parseInt(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
