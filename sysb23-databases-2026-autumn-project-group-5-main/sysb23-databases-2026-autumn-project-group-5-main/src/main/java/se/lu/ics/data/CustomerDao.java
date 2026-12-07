package se.lu.ics.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import se.lu.ics.models.Customer;
import se.lu.ics.models.CustomerSpending;
import se.lu.ics.models.LoyaltyLevel;

/**
 * Reads and writes customers in the Customer table.
 * Always use PreparedStatement to protect against SQL injection.
 */
public class CustomerDao {

    // Shared SELECT for every query that returns customers with their loyalty level
    private static final String SELECT_CUSTOMER = "SELECT c.CustomerID, c.CustomerNo, c.CustomerName, c.CustomerAddress, "
            + "l.LoyaltyLevelNo, l.LevelName, l.DiscountPercentage "
            + "FROM Customer c "
            + "JOIN LoyaltyLevel l ON c.LoyaltyLevelNo = l.LoyaltyLevelNo ";

    public List<Customer> findAll() throws DaoException {
        String sql = SELECT_CUSTOMER + "ORDER BY c.CustomerNo";

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()) {

            List<Customer> customers = new ArrayList<>();
            while (resultSet.next()) {
                customers.add(mapCustomer(resultSet));
            }
            return customers;

        } catch (SQLException e) {
            throw new DaoException("Could not load customers. Check your connection and try again.", e);
        }
    }

    public List<Customer> findByCustomerNo(String customerNo) throws DaoException {
        String sql = SELECT_CUSTOMER + " WHERE c.CustomerNo LIKE ?";
        List<Customer> customers = new ArrayList<>();

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setString(1, "%" + customerNo + "%");
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                while (resultSet.next()) {
                    customers.add(mapCustomer(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DaoException("Could not search for customers.", e);
        }

        return customers;
    }

    public void insert(Customer customer) throws DaoException {
        String sql = "INSERT INTO Customer (CustomerNo, CustomerName, CustomerAddress, LoyaltyLevelNo) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setString(1, customer.getCustomerNo());
            preparedStatement.setString(2, customer.getName());
            preparedStatement.setString(3, customer.getAddress());
            preparedStatement.setString(4, customer.getLoyaltyLevel().getLoyaltyLevelNo());
            preparedStatement.executeUpdate();

        } catch (SQLException e) {
            throw new DaoException("Could not register customer " + customer.getCustomerNo()
                    + ". The customer number may already be in use.", e);
        }
    }

public void update(Customer customer) throws DaoException {
    String sql = "UPDATE Customer "
            + "SET CustomerNo = ?, CustomerName = ?, CustomerAddress = ?, LoyaltyLevelNo = ? "
            + "WHERE CustomerID = ?";

    try (Connection connection = ConnectionHandler.getConnection();
            PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

        preparedStatement.setString(1, customer.getCustomerNo());
        preparedStatement.setString(2, customer.getName());
        preparedStatement.setString(3, customer.getAddress());
        preparedStatement.setString(4, customer.getLoyaltyLevel().getLoyaltyLevelNo());
        preparedStatement.setInt(5, customer.getCustomerId());
        preparedStatement.executeUpdate();

    } catch (SQLException e) {
        // 2627/2601 = SQL Server's error codes for a duplicate value in a UNIQUE column
        if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
            throw new DaoException("Customer number " + customer.getCustomerNo()
                    + " is already used by another customer.", e);
        }
        throw new DaoException("Could not update customer " + customer.getCustomerNo() + ".", e);
    }
}

    // Grade C
    public void delete(int customerId) throws DaoException {
        String sql = "DELETE FROM Customer WHERE CustomerID = ?";

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)) {

            preparedStatement.setInt(1, customerId);
            preparedStatement.executeUpdate();

        } catch (SQLException e) {
            throw new DaoException("Could not delete customer. Customers with orders cannot be deleted.", e);
        }
    }

    // Grade A: the customer(s) who spent the most money (all of them if there is a
    // tie).
    // Uses the price stored on each order line, i.e. the price actually paid
    // (any loyalty discount is already applied when the order line is created).
    public List<CustomerSpending> findTopSpenders() throws DaoException {
        String sql = "SELECT c.CustomerID, c.CustomerNo, c.CustomerName, c.CustomerAddress, "
                + "l.LoyaltyLevelNo, l.LevelName, l.DiscountPercentage, "
                + "SUM(ol.Quantity * ol.UnitPrice * (1 - co.DiscountPercentage / 100.0)) AS AmountSpent, "
                + "RANK() OVER (ORDER BY SUM(ol.Quantity * ol.UnitPrice * (1 - co.DiscountPercentage / 100.0)) DESC) AS SpendingRank "
                + "FROM Customer c "
                + "JOIN LoyaltyLevel l ON c.LoyaltyLevelNo = l.LoyaltyLevelNo "
                + "JOIN CustomerOrder co ON co.CustomerID = c.CustomerID "
                + "JOIN OrderLine ol ON ol.OrderID = co.OrderID "
                + "GROUP BY c.CustomerID, c.CustomerNo, c.CustomerName, c.CustomerAddress, "
                + "l.LoyaltyLevelNo, l.LevelName, l.DiscountPercentage "
                + "ORDER BY SpendingRank";

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()) {

            List<CustomerSpending> topSpenders = new ArrayList<>();
            while (resultSet.next()) {
                if (resultSet.getInt("SpendingRank") != 1) {
                    break;
                }
                Customer customer = mapCustomer(resultSet);
                BigDecimal spent = resultSet.getBigDecimal("AmountSpent").setScale(2, RoundingMode.HALF_UP);
                topSpenders.add(new CustomerSpending(customer, spent));
            }
            return topSpenders;

        } catch (SQLException e) {
            throw new DaoException("Could not find the top-spending customers.", e);
        }
    }

    // Builds a Customer (with its LoyaltyLevel) from the current row
    private Customer mapCustomer(ResultSet resultSet) throws SQLException {
        LoyaltyLevel loyaltyLevel = new LoyaltyLevel(
                resultSet.getString("LoyaltyLevelNo").trim(),
                resultSet.getString("LevelName"),
                resultSet.getBigDecimal("DiscountPercentage"));

        return new Customer(
                resultSet.getInt("CustomerID"),
                resultSet.getString("CustomerNo").trim(),
                resultSet.getString("CustomerName"),
                resultSet.getString("CustomerAddress"),
                loyaltyLevel);
    }
}