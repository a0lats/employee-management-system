package model;

import java.time.LocalDate;

/** Personal details of an employee (demographics table). */
public class Demographics {
    private LocalDate dob;
    private String mobilePhone;
    private String emergencyContactName;
    private String emergencyContactMobile;

    public Demographics() {
    }

    public Demographics(LocalDate dob, String mobilePhone, String emergencyContactName,
                        String emergencyContactMobile) {
        this.dob = dob;
        this.mobilePhone = mobilePhone;
        this.emergencyContactName = emergencyContactName;
        this.emergencyContactMobile = emergencyContactMobile;
    }

    public LocalDate getDob() { return dob; }
    public void setDob(LocalDate dob) { this.dob = dob; }
    public String getMobilePhone() { return mobilePhone; }
    public void setMobilePhone(String mobilePhone) { this.mobilePhone = mobilePhone; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String name) { this.emergencyContactName = name; }
    public String getEmergencyContactMobile() { return emergencyContactMobile; }
    public void setEmergencyContactMobile(String mobile) { this.emergencyContactMobile = mobile; }

    public Demographics copy() {
        return new Demographics(dob, mobilePhone, emergencyContactName, emergencyContactMobile);
    }
}
