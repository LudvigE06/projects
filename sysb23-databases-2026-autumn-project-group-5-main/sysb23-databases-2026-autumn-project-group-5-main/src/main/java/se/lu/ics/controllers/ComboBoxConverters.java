package se.lu.ics.controllers;

import javafx.util.StringConverter;

import se.lu.ics.models.Customer;
import se.lu.ics.models.Product;

/**
 * Decides what the order windows' drop-down lists show for each customer and product,
 * e.g. "CUST001 - Alice Andersson". Without a converter, a ComboBox shows the object's
 * toString(), which for Customer and Product is just a memory address.
 */
public class ComboBoxConverters {

    private ComboBoxConverters() {
        // Only static methods, so no objects of this class are needed
    }

    /**
     * @return a converter that shows a customer as "CUST001 - Alice Andersson"
     */
    public static StringConverter<Customer> forCustomers() {
        return new StringConverter<>() {
            @Override
            public String toString(Customer customer) {
                // null when nothing is chosen yet
                return customer == null ? "" : customer.getCustomerNo() + " - " + customer.getName();
            }

            @Override
            public Customer fromString(String text) {
                return null; // only used when the user can type in the list, which they can't here
            }
        };
    }

    /**
     * @return a converter that shows a product as "PROD001 - Laptop"
     */
    public static StringConverter<Product> forProducts() {
        return new StringConverter<>() {
            @Override
            public String toString(Product product) {
                return product == null ? "" : product.getProductNo() + " - " + product.getProductName();
            }

            @Override
            public Product fromString(String text) {
                return null;
            }
        };
    }
}
