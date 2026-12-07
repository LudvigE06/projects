package se.lu.ics.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A customer order. Maps to the CustomerOrder table.
 * orderId is the surrogate key, orderNo is the ID shown to the user (e.g. ORD001).
 *
 * The total is not a column in the database. OrderDao lets SQL Server calculate it
 * (quantity x unit price, added up over the order's lines) and passes it in here.
 * The lines themselves are read with OrderLineDao when the user selects an order,
 * and stored here with setOrderLines.
 */
public class Order {
    private static final BigDecimal ONE_HUNDRED_PERCENT = BigDecimal.valueOf(100);

    private int orderId;
    private String orderNo;
    private LocalDate orderDate;
    private Customer customer;
    private BigDecimal total;
    private List<OrderLine> orderLines;
    // The discount saved on the order when it was placed (CustomerOrder table)
    private BigDecimal discountPercentage;

    /**
     * Creates a new order that is not saved yet. It has no lines, so its total is 0.
     *
     * @param orderId   0, because SQL Server creates the real OrderID when the order is saved
     * @param orderNo   the number the user sees, e.g. ORD013
     * @param orderDate the date the order was placed
     * @param customer  the customer who placed the order
     */
    public Order(int orderId, String orderNo, LocalDate orderDate, Customer customer) {
        this(orderId, orderNo, orderDate, customer, BigDecimal.ZERO);
    }

    /**
     * Used by OrderDao when it reads an order, and its total, from the database.
     *
     * @param orderId   the order's surrogate key (OrderID)
     * @param orderNo   the number the user sees, e.g. ORD001
     * @param orderDate the date the order was placed
     * @param customer  the customer who placed the order
     * @param total     the sum of quantity x unit price over the order's lines
     */
    public Order(int orderId, String orderNo, LocalDate orderDate, Customer customer, BigDecimal total) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.orderDate = orderDate;
        this.customer = customer;
        this.total = total;
        this.orderLines = new ArrayList<>();
    }

    public int getOrderId() {
        return orderId;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public Customer getCustomer() {
        return customer;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(BigDecimal discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    // Returns a copy, so code outside this class can't change the order's list by accident
    public List<OrderLine> getOrderLines() {
        return new ArrayList<>(orderLines);
    }

    public void setOrderLines(List<OrderLine> orderLines) {
        this.orderLines = new ArrayList<>(orderLines);
    }

    /**
     * The order total, shown for each order on the Orders tab.
     *
     * @return the total price of all products in the order, before any discount
     */
    public BigDecimal getTotal() {
        return total;
    }

    /**
     * The order total after the customer's loyalty discount, for example 10% for
     * Gold customers. Uses the discount saved on the order when it was placed, so
     * the total stays the same if the customer's loyalty level changes later. The
     * percentage comes from the LoyaltyLevel table, so a new loyalty level with
     * another discount works without code changes.
     *
     * @return the total after the order's discount, rounded to whole öre
     */
    public BigDecimal getTotalWithDiscount() {
        BigDecimal discount = discountPercentage;
        // An order that isn't saved yet has no saved discount, so it gets the
        // customer's discount right now (the same one OrderDao saves with the order)
        if (discount == null) {
            discount = customer.getLoyaltyLevel().getDiscountPercentage();
        }

        // 10% discount means the customer pays (100 - 10) / 100 = 0.9 of the total
        BigDecimal shareToPay = ONE_HUNDRED_PERCENT.subtract(discount)
                .divide(ONE_HUNDRED_PERCENT);

        // Round to whole öre (2 decimals), the normal way (0.005 rounds up)
        return total.multiply(shareToPay).setScale(2, RoundingMode.HALF_UP);
    }
}
