package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A full-time employee of Company Z, including job title, division, address and demographics. */
public class Employee extends Person {
    private int empId;              // 0 until the database generates it
    private LocalDate hireDate;
    private BigDecimal salary;
    private String ssn;
    private int jobTitleId;
    private String jobTitle;
    private int divisionId;
    private String division;
    private Address address = new Address();
    private Demographics demographics = new Demographics();

    public int getEmpId() { return empId; }
    public void setEmpId(int empId) { this.empId = empId; }
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    public BigDecimal getSalary() { return salary; }
    public void setSalary(BigDecimal salary) { this.salary = salary; }
    public String getSsn() { return ssn; }
    public void setSsn(String ssn) { this.ssn = ssn; }
    public int getJobTitleId() { return jobTitleId; }
    public void setJobTitleId(int jobTitleId) { this.jobTitleId = jobTitleId; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public int getDivisionId() { return divisionId; }
    public void setDivisionId(int divisionId) { this.divisionId = divisionId; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }
    public Demographics getDemographics() { return demographics; }
    public void setDemographics(Demographics demographics) { this.demographics = demographics; }

    /** SSN with only the last four digits visible, for lists and general employees. */
    public String getMaskedSsn() {
        if (ssn == null || ssn.length() < 4) {
            return "***-**-****";
        }
        return "***-**-" + ssn.substring(ssn.length() - 4);
    }

    /** Deep copy so an edit can be cancelled without changing the original. */
    public Employee copy() {
        Employee c = new Employee();
        c.empId = empId;
        c.firstName = firstName;
        c.lastName = lastName;
        c.email = email;
        c.hireDate = hireDate;
        c.salary = salary;
        c.ssn = ssn;
        c.jobTitleId = jobTitleId;
        c.jobTitle = jobTitle;
        c.divisionId = divisionId;
        c.division = division;
        c.address = address == null ? new Address() : address.copy();
        c.demographics = demographics == null ? new Demographics() : demographics.copy();
        return c;
    }

    @Override
    public String toSummary() {
        return String.format("%-5d %-22s %-24s %-12s %s",
                empId, getFullName(), jobTitle == null ? "-" : jobTitle,
                division == null ? "-" : division, getMaskedSsn());
    }
}
