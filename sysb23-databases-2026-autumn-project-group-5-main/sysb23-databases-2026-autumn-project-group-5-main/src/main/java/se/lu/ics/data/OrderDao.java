package se.lu.ics.data;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import se.lu.ics.models.Customer;
import se.lu.ics.models.LoyaltyLevel;
import se.lu.ics.models.Order;
import se.lu.ics.models.OrderLine;

/**
 * Reads and writes orders in the CustomerOrder table.
 * Always use PreparedStatement to protect against SQL injection.
 */
public class OrderDao {
    private final OrderLineDao orderLineDao = new OrderLineDao();

    // Every query that returns orders starts with this SELECT. Each method adds its
    // own WHERE and/or ORDER BY after it.
    //
    // - The two JOINs bring in the customer and their loyalty level, so one query
    // gives everything mapToOrder needs to build a complete Order object.
    // - OrderDiscountPercentage is the discount saved on the order when it was
    // placed. It is renamed because LoyaltyLevel has a DiscountPercentage too.
    // - OrderTotal is calculated by SQL Server: for each order, the subquery adds
    // up quantity x unit price over that order's lines. ISNULL turns the result
    // into 0 for an order that has no lines yet (SUM of nothing is NULL).
    private static final String SELECT_ORDERS = """
            SELECT co.OrderID, co.OrderNo, co.OrderDate, co.DiscountPercentage AS OrderDiscountPercentage,
                   c.CustomerID, c.CustomerNo, c.CustomerName, c.CustomerAddress,
                   ll.LoyaltyLevelNo, ll.LevelName, ll.DiscountPercentage,
                   (SELECT ISNULL(SUM(ol.Quantity * ol.UnitPrice), 0)
                    FROM OrderLine ol
                    WHERE ol.OrderID = co.OrderID) AS OrderTotal
            FROM CustomerOrder co
            JOIN Customer c ON co.CustomerID = c.CustomerID
            JOIN LoyaltyLevel ll ON c.LoyaltyLevelNo = ll.LoyaltyLevelNo
            """;

    /**
     * Finds every order.
     *
     * @return every order, sorted by order number
     */
    public List<Order> findAll() throws DaoException {

        List<Order> orders = new ArrayList<>();

        String sql = SELECT_ORDERS + """
                ORDER BY co.OrderNo
                """;

        // try-with-resources: the connection, statement and result set are closed
        // automatically when the block ends, even if an error happens
        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            // One row in the result = one order
            while (rs.next()) {
                orders.add(mapToOrder(rs));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch orders", e);
        }

        return orders;
    }

    /**
     * Finds orders by order number, customer ID or customer name. Part of any of
     * them is enough, so "ORD01" finds ORD010 to ORD019 and "003" finds ORD003 and the
     * orders of CUST003.
     *
     * @param searchText what the user typed, e.g. ORD001, CUST001, Alice or 003
     * @return the matching orders, sorted by order number
     */
    public List<Order> search(String searchText) throws DaoException {

        List<Order> orders = new ArrayList<>();

        // All three columns only have to contain the text (% means "anything" in LIKE),
        // so "ORD01" finds ORD010 and "Alice" finds "Alice Andersson".
        String sql = SELECT_ORDERS + """
                WHERE co.OrderNo LIKE ?
                   OR c.CustomerNo LIKE ?
                   OR c.CustomerName LIKE ?
                ORDER BY co.OrderNo
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchText + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            stmt.setString(3, pattern);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapToOrder(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not search for orders", e);
        }

        return orders;
    }

    /**
     * Finds one order by the number the user sees.
     *
     * @param orderNo the order number, e.g. ORD001
     * @return the order, or an empty Optional if no order has that number
     */
    public Optional<Order> findByOrderNo(String orderNo) throws DaoException {

        String sql = SELECT_ORDERS + """
                WHERE co.OrderNo = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            // The ? in the SQL is filled in here. Because the value is sent separately
            // from the SQL text, it can never change the query: this is what protects
            // against SQL injection.
            stmt.setString(1, orderNo);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapToOrder(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not find order " + orderNo, e);
        }

        // Optional instead of null, so the caller can't forget there may be no order
        return Optional.empty();
    }

    /**
     * Finds the customer's latest order.
     *
     * @param customerId the customer's surrogate key (CustomerID)
     * @return the latest order, or an empty Optional if the customer has no orders
     */
    public Optional<Order> findLatestByCustomer(int customerId) throws DaoException {

        // Newest first. If two orders have the same date, the one created last has the
        // highest OrderID (IDENTITY counts upwards), so it wins the tie.
        String sql = SELECT_ORDERS + """
                WHERE co.CustomerID = ?
                ORDER BY co.OrderDate DESC, co.OrderID DESC
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);

            try (ResultSet rs = stmt.executeQuery()) {
                // Only the first row is read: that is the latest order
                if (rs.next()) {
                    return Optional.of(mapToOrder(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not find the latest order for customer", e);
        }

        return Optional.empty();
    }

    /**
     * Finds all of a customer's orders.
     *
     * @param customerId the customer's surrogate key (CustomerID)
     * @return the customer's orders, newest first
     */
    public List<Order> findByCustomer(int customerId) throws DaoException {

        List<Order> orders = new ArrayList<>();

        String sql = SELECT_ORDERS + """
                WHERE co.CustomerID = ?
                ORDER BY co.OrderDate DESC, co.OrderID DESC
                """;

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    orders.add(mapToOrder(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DaoException("Could not fetch the customer's orders", e);
        }

        return orders;
    }

    /**
     * Creates the number for a new order: the highest existing number + 1.
     *
     * @return the next order number, e.g. ORD013 when the highest one is ORD012
     */
    public String findNextOrderNo() throws DaoException {

        // SUBSTRING skips "ORD" and keeps the digits, CAST turns them into a number.
        // MAX is NULL when there are no orders yet, and ISNULL turns that into 0.
        String sql = """
                SELECT ISNULL(MAX(CAST(SUBSTRING(OrderNo, 4, 8) AS INT)), 0) + 1 AS NextNumber
                FROM CustomerOrder
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            // MAX always returns exactly one row
            rs.next();
            // %03d writes the number with at least three digits: 13 becomes "013"
            return String.format("ORD%03d", rs.getInt("NextNumber"));

        } catch (SQLException e) {
            throw new DaoException("Could not create a new order number", e);
        }
    }

    /**
     * Saves a new order and all of its lines at the same time. The order gets the
     * customer's discount right now, so it keeps that discount if the customer's
     * loyalty level changes later.
     *
     * @param order the new order with its lines (order.getOrderLines()); its
     *              orderId is ignored because SQL Server creates it
     */
    public void insert(Order order) throws DaoException {

        // OrderID is not in the list: SQL Server creates it (IDENTITY)
        String sql = """
                INSERT INTO CustomerOrder (OrderNo, OrderDate, CustomerID, DiscountPercentage)
                VALUES (?, ?, ?,?)
                """;

        try (Connection conn = ConnectionHandler.getConnection()) {

            // A transaction: the order and its lines are saved together, or not at all.
            // Without it, an error halfway would leave an order with only some of its
            // products, which is how Marvix loses items today.
            conn.setAutoCommit(false);

            // RETURN_GENERATED_KEYS asks SQL Server to send back the OrderID it created,
            // because the order lines need it
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                stmt.setString(1, order.getOrderNo());
                // JDBC wants java.sql.Date, so the LocalDate is converted
                stmt.setDate(2, Date.valueOf(order.getOrderDate()));
                // The order points to its customer with the customer's surrogate key
                stmt.setInt(3, order.getCustomer().getCustomerId());
                stmt.setBigDecimal(4, order.getCustomer().getLoyaltyLevel().getDiscountPercentage());
                stmt.executeUpdate();

                int orderId;
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    keys.next();
                    orderId = keys.getInt(1);
                }

                // Same connection as the order, so the lines are part of the transaction
                for (OrderLine orderLine : order.getOrderLines()) {
                    orderLineDao.insert(conn, orderId, orderLine);
                }

                conn.commit();
            } catch (SQLException e) {
                // Undo everything this transaction did, then report the error below
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DaoException("Could not register order " + order.getOrderNo(), e);
        }
    }

    /**
     * Deletes an order together with all of its lines.
     *
     * @param orderId the order's surrogate key (OrderID)
     */
    public void delete(int orderId) throws DaoException {

        // The lines must go first: the foreign key from OrderLine to CustomerOrder
        // doesn't allow an order to be deleted while lines still point to it
        String deleteLinesSql = """
                DELETE FROM OrderLine
                WHERE OrderID = ?
                """;
        String deleteOrderSql = """
                DELETE FROM CustomerOrder
                WHERE OrderID = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection()) {

            // A transaction, so the lines and the order are deleted together or not at all
            conn.setAutoCommit(false);

            try (PreparedStatement deleteLines = conn.prepareStatement(deleteLinesSql);
                    PreparedStatement deleteOrder = conn.prepareStatement(deleteOrderSql)) {

                deleteLines.setInt(1, orderId);
                deleteLines.executeUpdate();

                deleteOrder.setInt(1, orderId);
                deleteOrder.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DaoException("Could not delete the order", e);
        }
    }

    /**
     * Counts all orders in the system.
     *
     * @return the number of orders
     */
    public int countOrders() throws DaoException {

        String sql = """
                SELECT COUNT(*) AS NumberOfOrders
                FROM CustomerOrder
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            // COUNT(*) always returns exactly one row
            rs.next();
            return rs.getInt("NumberOfOrders");

        } catch (SQLException e) {
            throw new DaoException("Could not count orders", e);
        }
    }

    /**
     * Finds the orders that contain every type of product.
     *
     * @return the orders that contain every product in the Product table
     */
    public List<Order> findOrdersWithEveryProduct() throws DaoException {

        List<Order> orders = new ArrayList<>();

        // Read the subquery from the inside out:
        // 1. GROUP BY OrderID makes one group per order, containing that order's lines.
        // 2. COUNT(DISTINCT ProductID) counts how many DIFFERENT products the order has
        // (DISTINCT, so the same product on two lines only counts once).
        // 3. HAVING keeps only the orders where that number equals the number of
        // products in the Product table, i.e. orders that contain every product.
        String sql = SELECT_ORDERS + """
                WHERE co.OrderID IN (
                    SELECT OrderID
                    FROM OrderLine
                    GROUP BY OrderID
                    HAVING COUNT(DISTINCT ProductID) = (SELECT COUNT(*) FROM Product)
                )
                ORDER BY co.OrderNo
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                orders.add(mapToOrder(rs));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch orders that contain every product", e);
        }

        return orders;
    }

    /**
     * The product filter on the Orders tab: finds the orders that contain all of
     * the chosen products. When the user ticks every product, the Orders tab calls
     * findOrdersWithEveryProduct instead.
     *
     * @param productIds the ProductIDs of the chosen products (no duplicates)
     * @return the orders that contain all of these products, sorted by order number
     */
    public List<Order> findOrdersWithProducts(List<Integer> productIds) throws DaoException {

        List<Order> orders = new ArrayList<>();

        // One "?" per product, so three products give "?, ?, ?". Only question marks
        // are put into the SQL text, never the IDs themselves, so this is still safe
        // from SQL injection.
        String placeholders = String.join(", ", Collections.nCopies(productIds.size(), "?"));

        // The same idea as findOrdersWithEveryProduct, but only for the chosen
        // products:
        // 1. WHERE keeps only the lines for the chosen products.
        // 2. COUNT(DISTINCT ProductID) counts how many of them each order has
        // (DISTINCT, so a product on two lines with different prices only counts once).
        // 3. HAVING keeps the orders that have all of them.
        String sql = SELECT_ORDERS + """
                WHERE co.OrderID IN (
                    SELECT OrderID
                    FROM OrderLine
                    WHERE ProductID IN (%s)
                    GROUP BY OrderID
                    HAVING COUNT(DISTINCT ProductID) = ?
                )
                ORDER BY co.OrderNo
                """.formatted(placeholders);

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Parameters are numbered from 1: first the product IDs, then their count
            int parameter = 1;
            for (int productId : productIds) {
                stmt.setInt(parameter, productId);
                parameter++;
            }
            stmt.setInt(parameter, productIds.size());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapToOrder(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch the orders that contain the chosen products", e);
        }

        return orders;
    }

    // Private helper: turns the current row of a SELECT_ORDERS query into an Order
    // object, so the same code isn't repeated in every method
    private Order mapToOrder(ResultSet rs) throws SQLException {

        LoyaltyLevel loyaltyLevel = new LoyaltyLevel(
                rs.getString("LoyaltyLevelNo").trim(),
                rs.getString("LevelName"),
                rs.getBigDecimal("DiscountPercentage"));

        // CustomerNo and OrderNo are CHAR(11), so SQL Server pads them with spaces
        // ("CUST001 "). trim() removes them.
        Customer customer = new Customer(
                rs.getInt("CustomerID"),
                rs.getString("CustomerNo").trim(),
                rs.getString("CustomerName"),
                rs.getString("CustomerAddress"),
                loyaltyLevel);

        Date orderDate = rs.getDate("OrderDate"); // OrderDate is allowed to be NULL in the table

        Order order = new Order(
                rs.getInt("OrderID"),
                rs.getString("OrderNo").trim(),
                orderDate == null ? null : orderDate.toLocalDate(),
                customer,
                rs.getBigDecimal("OrderTotal"));
        order.setDiscountPercentage(rs.getBigDecimal("OrderDiscountPercentage"));
        return order;
    }
}
