package se.lu.ics.models;

import java.math.BigDecimal;

/**
 * One line in an order. Maps to the OrderLine table.
 * The line number is unique within its order only.
 */
public class OrderLine {
    private int lineNumber;
    private int quantity;
    private BigDecimal unitPrice;
    private Product product;

    public OrderLine(int lineNumber, int quantity, BigDecimal unitPrice, Product product) {
        this.lineNumber = lineNumber;
        setQuantity(quantity);
        setUnitPrice(unitPrice);
        setProduct(product);
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        if (quantity < 1 || quantity > 100) {
            throw new IllegalArgumentException("Quantity must be between 1 and 100");
        }
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Unit price cannot be null or negative");
        }
        this.unitPrice = unitPrice;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null");
        }
        this.product = product;
    }

    /**
     * Returns quantity multiplied by unit price.
     */
    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}