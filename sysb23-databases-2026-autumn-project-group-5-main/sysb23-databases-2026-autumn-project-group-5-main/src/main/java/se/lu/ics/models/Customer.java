package se.lu.ics.models;

/**
 * A Marvix customer. Maps to the Customer table.
 * customerId is the surrogate key, customerNo is the ID shown to the user (e.g.
 * CUST001).
 */
public class Customer {
    private final int customerId;
    private final String customerNo;
    private final String name;
    private final String address;
    private final LoyaltyLevel loyaltyLevel;

    public Customer(int customerId, String customerNo, String name, String address, LoyaltyLevel loyaltyLevel) {
        this.customerId = customerId;
        this.customerNo = customerNo;
        this.name = name;
        this.address = address;
        this.loyaltyLevel = loyaltyLevel;
    }

    public LoyaltyLevel getLoyaltyLevel() {
        return loyaltyLevel;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public int getCustomerId() {
        return customerId;
    }

    public String getCustomerNo() {
        return customerNo;
    }

    @Override
    public String toString() {
        return customerNo + " - " + name;
    }

}
