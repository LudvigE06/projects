package se.lu.ics.models;

import java.math.BigDecimal;

/**
 * A customer loyalty level, for example Standard or Gold.
 * Maps to the LoyaltyLevel table.
 */
public class LoyaltyLevel {
    private final String loyaltyLevelNo;
    private final String levelName;
    private final BigDecimal discountPercentage;

    public LoyaltyLevel(String loyaltyLevelNo, String levelName, BigDecimal discountPercentage) {
        this.loyaltyLevelNo = loyaltyLevelNo;
        this.levelName = levelName;
        this.discountPercentage = discountPercentage;
    }

    public String getLevelName() {
        return levelName;
    }

    @Override
    public String toString() {
        return levelName;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public String getLoyaltyLevelNo() {
        return loyaltyLevelNo;
    }


}
