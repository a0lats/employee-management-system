package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One pay statement (payroll table row). */
public class PayStatement {
    private int payId;
    private int empId;
    private LocalDate payDate;
    private BigDecimal earnings;
    private BigDecimal fedTax;
    private BigDecimal fedMed;
    private BigDecimal fedSS;
    private BigDecimal stateTax;
    private BigDecimal retire401k;
    private BigDecimal healthCare;

    public PayStatement(int payId, int empId, LocalDate payDate, BigDecimal earnings,
                        BigDecimal fedTax, BigDecimal fedMed, BigDecimal fedSS, BigDecimal stateTax,
                        BigDecimal retire401k, BigDecimal healthCare) {
        this.payId = payId;
        this.empId = empId;
        this.payDate = payDate;
        this.earnings = earnings;
        this.fedTax = fedTax;
        this.fedMed = fedMed;
        this.fedSS = fedSS;
        this.stateTax = stateTax;
        this.retire401k = retire401k;
        this.healthCare = healthCare;
    }

    public int getPayId() { return payId; }
    public int getEmpId() { return empId; }
    public LocalDate getPayDate() { return payDate; }
    public BigDecimal getEarnings() { return earnings; }
    public BigDecimal getFedTax() { return fedTax; }
    public BigDecimal getFedMed() { return fedMed; }
    public BigDecimal getFedSS() { return fedSS; }
    public BigDecimal getStateTax() { return stateTax; }
    public BigDecimal getRetire401k() { return retire401k; }
    public BigDecimal getHealthCare() { return healthCare; }

    public BigDecimal getTotalDeductions() {
        return fedTax.add(fedMed).add(fedSS).add(stateTax).add(retire401k).add(healthCare);
    }

    public BigDecimal getNetPay() {
        return earnings.subtract(getTotalDeductions());
    }
}
