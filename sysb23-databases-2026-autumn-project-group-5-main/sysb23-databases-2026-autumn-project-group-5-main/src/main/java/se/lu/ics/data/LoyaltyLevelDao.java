package se.lu.ics.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import se.lu.ics.models.LoyaltyLevel;

/**
 * Reads loyalty levels from the LoyaltyLevel table.
 */
public class LoyaltyLevelDao {

    public List<LoyaltyLevel> findAll() throws DaoException {
        String sql = "SELECT LoyaltyLevelNo, LevelName, DiscountPercentage "
                + "FROM LoyaltyLevel "
                + "ORDER BY LoyaltyLevelNo";

        try (Connection connection = ConnectionHandler.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()) {

            List<LoyaltyLevel> loyaltyLevels = new ArrayList<>();
            while (resultSet.next()) {
                loyaltyLevels.add(new LoyaltyLevel(
                        resultSet.getString("LoyaltyLevelNo").trim(),
                        resultSet.getString("LevelName"),
                        resultSet.getBigDecimal("DiscountPercentage")));
            }
            return loyaltyLevels;

        } catch (SQLException e) {
            throw new DaoException("Could not load loyalty levels. Check your connection and try again.", e);
        }
    }
}