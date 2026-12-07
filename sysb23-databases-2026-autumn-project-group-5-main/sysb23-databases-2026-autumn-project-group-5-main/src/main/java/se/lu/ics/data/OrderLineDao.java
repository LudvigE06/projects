package se.lu.ics.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import se.lu.ics.models.OrderLine;
import se.lu.ics.models.Product;

/**
 * Reads and writes order lines in the OrderLine table.
 * Always use PreparedStatement to protect against SQL injection.
 *
 * An order line is identified by BOTH OrderID and LineNumber (that is its primary
 * key), so every method that works on one line takes both.
 */
public class OrderLineDao {

    /**
     * Finds an order's lines: which products it contains, and how many of each.
     *
     * @param orderId the order's surrogate key (OrderID)
     * @return the order's lines, sorted by line number
     */
    public List<OrderLine> findByOrder(int orderId) throws DaoException {

        List<OrderLine> orderLines = new ArrayList<>();

        // JOIN Product so that each line also knows which product it is (number and name)
        String sql = """
                SELECT ol.LineNumber, ol.Quantity, ol.UnitPrice,
                       p.ProductID, p.ProductNo, p.ProductName, p.ProductPrice
                FROM OrderLine ol
                JOIN Product p ON ol.ProductID = p.ProductID
                WHERE ol.OrderID = ?
                ORDER BY ol.LineNumber
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    orderLines.add(mapToOrderLine(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch the order's lines", e);
        }

        return orderLines;
    }

    /**
     * Line numbers must be unique within one order, so a new line gets the
     * highest number in the order + 1.
     *
     * @param orderId the order's surrogate key (OrderID)
     * @return the next free line number: 1 for an order with no lines yet
     */
    public int findNextLineNumber(int orderId) throws DaoException {

        // MAX(...) is NULL when the order has no lines, and ISNULL turns that into 0
        String sql = """
                SELECT ISNULL(MAX(LineNumber), 0) + 1 AS NextLineNumber
                FROM OrderLine
                WHERE OrderID = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);

            try (ResultSet rs = stmt.executeQuery()) {
                // MAX always returns exactly one row
                rs.next();
                return rs.getInt("NextLineNumber");
            }

        } catch (SQLException e) {
            throw new DaoException("Could not find the next line number", e);
        }
    }

    /**
     * Adds a line (a product) to an existing order.
     *
     * @param orderId   the order the line belongs to
     * @param orderLine the new line, with its line number, quantity, unit price and product
     */
    public void insert(int orderId, OrderLine orderLine) throws DaoException {

        try (Connection conn = ConnectionHandler.getConnection()) {
            insert(conn, orderId, orderLine);
        } catch (SQLException e) {
            throw new DaoException("Could not add the product to the order", e);
        }
    }

    // Does the actual INSERT on a connection the caller has opened. OrderDao uses this
    // when it saves a new order, so the order and its lines share one transaction.
    // No "public": only classes in the data package can call it.
    void insert(Connection conn, int orderId, OrderLine orderLine) throws SQLException {

        String sql = """
                INSERT INTO OrderLine (OrderID, LineNumber, Quantity, UnitPrice, ProductID)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);
            stmt.setInt(2, orderLine.getLineNumber());
            stmt.setInt(3, orderLine.getQuantity());
            // The line stores the price at the moment of ordering, so old orders keep
            // their price even if the product's price changes later
            stmt.setBigDecimal(4, orderLine.getUnitPrice());
            stmt.setInt(5, orderLine.getProduct().getProductId());

            stmt.executeUpdate();
        }
    }

    /**
     * Changes the quantity of an order line.
     *
     * @param orderId    the order the line belongs to
     * @param lineNumber the line to change
     * @param quantity   the new quantity, 1-100
     */
    public void updateQuantity(int orderId, int lineNumber, int quantity) throws DaoException {

        String sql = """
                UPDATE OrderLine
                SET Quantity = ?
                WHERE OrderID = ? AND LineNumber = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, quantity);
            stmt.setInt(2, orderId);
            stmt.setInt(3, lineNumber);

            stmt.executeUpdate();

        } catch (SQLException e) {
            // The CHECK constraint in the database also refuses quantities outside
            // 1-100, so a wrong quantity would end up here as well
            throw new DaoException("Could not change the quantity", e);
        }
    }

    /**
     * Removes a line (a product) from an order.
     *
     * @param orderId    the order the line belongs to
     * @param lineNumber the line to remove
     */
    public void delete(int orderId, int lineNumber) throws DaoException {

        String sql = """
                DELETE FROM OrderLine
                WHERE OrderID = ? AND LineNumber = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);
            stmt.setInt(2, lineNumber);

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new DaoException("Could not remove the order line", e);
        }
    }

    // Private helper: turns the current row of the findByOrder query into an OrderLine
    private OrderLine mapToOrderLine(ResultSet rs) throws SQLException {

        // The product is built first, because an order line needs its product
        Product product = new Product(
                rs.getInt("ProductID"),
                rs.getString("ProductNo").trim(), // CHAR(11) is padded with spaces
                rs.getString("ProductName"),
                rs.getBigDecimal("ProductPrice"));

        return new OrderLine(
                rs.getInt("LineNumber"),
                rs.getInt("Quantity"),
                rs.getBigDecimal("UnitPrice"),
                product);
    }
}
