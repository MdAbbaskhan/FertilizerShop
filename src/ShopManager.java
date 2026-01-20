import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ShopManager {

    public void showSummary() {
        try (Connection conn = DBConnection.getConnection()) {
            int totalItems = getTotalItems(conn);
            int totalQuantity = getTotalQuantity(conn);
            double averagePrice = getAveragePrice(conn);

            System.out.println("=== Shop Manager Summary ===");
            System.out.println("Total distinct items: " + totalItems);
            System.out.println("Total quantity of all items: " + totalQuantity);
            System.out.printf("Average item price: %.2f\n", averagePrice);

        } catch (SQLException e) {
            System.out.println("Error fetching shop summary: " + e.getMessage());
        }
    }

    private int getTotalItems(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM items";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }
            return 0;
        }
    }

    private int getTotalQuantity(Connection conn) throws SQLException {
        // Since quantity is stored as text in `item_no_of_packs` (varchar),
        // try to parse number from it, assuming format like "10 packs"
        String sql = "SELECT item_no_of_packs FROM items";
        int totalQuantity = 0;

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                String noOfPacksStr = rs.getString("item_no_of_packs");
                int qty = parseQuantity(noOfPacksStr);
                totalQuantity += qty;
            }
        }
        return totalQuantity;
    }

    private int parseQuantity(String noOfPacksStr) {
        // Simple parse number from start of string
        try {
            String[] parts = noOfPacksStr.trim().split(" ");
            return Integer.parseInt(parts[0]);
        } catch (Exception e) {
            return 0;
        }
    }

    private double getAveragePrice(Connection conn) throws SQLException {
        String sql = "SELECT AVG(item_price) AS avg_price FROM items";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            if (rs.next()) {
                return rs.getDouble("avg_price");
            }
            return 0;
        }
    }
}
