package se.lu.ics.models;

import java.math.BigDecimal;

/**
 * Represents a product sold by Marvix.
 * Maps to the Product table in the database.
 */
public class Product {
    private int productId;
    private String productNo;
    private String productName;
    private BigDecimal productPrice;

    public Product(int productId, String productNo, String productName, BigDecimal productPrice) {
        this.productId = productId;
        setProductNo(productNo);
        setProductName(productName);
        setProductPrice(productPrice);
    }

    /**
     * Creates a new product without a database ID.
     */
    public Product(String productNo, String productName, BigDecimal productPrice) {
        setProductNo(productNo);
        setProductName(productName);
        setProductPrice(productPrice);
    }

    public int getProductId() {
        return productId;
    }

    public String getProductNo() {
        return productNo;
    }

    public void setProductNo(String productNo) {
        if (productNo == null || productNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a product ID.");
        }
        this.productNo = productNo;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        if (productName == null || productName.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a product name.");
        }
        this.productName = productName;
    }

    public BigDecimal getProductPrice() {
        return productPrice;
    }

    public void setProductPrice(BigDecimal productPrice) {
        if (productPrice == null || productPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Please enter a valid, non-negative price.");
        }
        this.productPrice = productPrice;
    }

}
