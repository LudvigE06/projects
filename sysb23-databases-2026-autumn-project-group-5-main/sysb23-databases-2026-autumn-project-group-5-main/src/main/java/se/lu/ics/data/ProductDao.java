package se.lu.ics.data;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import se.lu.ics.models.Product;

/**
 * Reads and writes products in the Product table.
 * Always use PreparedStatement to protect against SQL injection.
 */
public class ProductDao {

    /**
     * Retrieves all products from the database.
     *
     * @return a list of all products
     * @throws DaoException if the database operation fails
     */
    public List<Product> findAll() throws DaoException {

        List<Product> products = new ArrayList<>();

        String sql = """
                SELECT ProductID, ProductNo, ProductName, ProductPrice
                FROM Product
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                products.add(mapToProduct(rs));
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch products", e);
        }

        return products;
    }

    /**
     * Searches for products by product number or name.
     *
     * @param searchText the text to search for
     * @return a list of matching products
     * @throws DaoException if the database operation fails
     */
    public List<Product> searchProducts(String searchText) throws DaoException {
        List<Product> products = new ArrayList<>();

        String sql = """
                SELECT ProductID, ProductNo, ProductName, ProductPrice
                FROM Product
                WHERE ProductNo LIKE ?
                OR ProductName LIKE ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, searchText + "%");
            stmt.setString(2, "%" + searchText + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapToProduct(rs));
                }

            }

        } catch (SQLException e) {
            throw new DaoException("Could not search for products.", e);
        }

        return products;

    }

    /**
     * Inserts a new product into the database.
     *
     * @param product the product to insert
     * @throws DaoException if the database operation fails
     */
    public void insert(Product product) throws DaoException {

        String sql = """
                INSERT INTO Product (ProductNo, ProductName, ProductPrice)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getProductNo());
            stmt.setString(2, product.getProductName());
            stmt.setBigDecimal(3, product.getProductPrice());

            stmt.executeUpdate();

        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
                throw new DaoException("Product ID already exists", e);
            }

            throw new DaoException("Could not insert product", e);
        }
    }

    /**
     * Updates an existing product in the database.
     *
     * @param product the product to update
     * @throws DaoException if the database operation fails
     */
    public void update(Product product) throws DaoException {

        String sql = """
                UPDATE Product
                SET ProductNo = ?, ProductName = ?, ProductPrice = ?
                WHERE ProductID = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getProductNo());
            stmt.setString(2, product.getProductName());
            stmt.setBigDecimal(3, product.getProductPrice());
            stmt.setInt(4, product.getProductId());

            stmt.executeUpdate();

        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
                throw new DaoException("Product number already exists", e);
            }
            throw new DaoException("Could not update product", e);
        }
    }

    /**
     * Deletes a product from the database.
     *
     * @param productId the ID of the product to delete
     * @throws DaoException if the database operation fails
     */
    public void delete(int productId) throws DaoException {

        String sql = """
                DELETE FROM Product
                WHERE ProductID = ?
                """;
        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, productId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new DaoException("Could not delete product", e);
        }
    }

    /**
     * Retrieves distinct products ordered by a specific customer.
     *
     * @param customerId the ID of the customer
     * @return a list of products ordered by the customer
     * @throws DaoException if the database operation fails
     */
    public List<Product> findByCustomer(int customerId) throws DaoException {

        List<Product> products = new ArrayList<>();

        String sql = """
                SELECT DISTINCT p.ProductID, p.ProductNo, p.ProductName, p.ProductPrice
                FROM Product p
                JOIN OrderLine ol ON p.ProductID = ol.ProductID
                JOIN CustomerOrder co ON ol.OrderID = co.OrderID
                WHERE co.CustomerID = ?
                """;

        try (Connection conn = ConnectionHandler.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapToProduct(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Could not fetch products for customer", e);
        }

        return products;
    }

    private Product mapToProduct(ResultSet rs) throws SQLException {

        int productId = rs.getInt("ProductID");
        String productNo = rs.getString("ProductNo").trim();
        String productName = rs.getString("ProductName");
        BigDecimal productPrice = rs.getBigDecimal("ProductPrice");

        return new Product(productId, productNo, productName, productPrice);
    }
}
