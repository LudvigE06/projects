package se.lu.ics.models;

import java.math.BigDecimal;

public class CustomerSpending {
    private final Customer customer;
    private final BigDecimal amountSpent;

    public CustomerSpending(Customer customer, BigDecimal amountSpent) {
        this.customer = customer;
        this.amountSpent = amountSpent;
    }

    public Customer getCustomer() {
        return customer;
    }

    public BigDecimal getAmountSpent() {
        return amountSpent;
    }
}

