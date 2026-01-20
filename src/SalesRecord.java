import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SalesRecord {

    public void viewSalesRecords() {
        String sql = "SELECT " +
                "s.sale_id, " +
                "s.customer_name, " +
                "s.phone_no, " +
                "s.sale_date, " +
                "s.total_amount, " +
                "GROUP_CONCAT(CONCAT(i.item_name, ' (Qty:', si.quantity, ')') SEPARATOR ', ') AS items_sold " +
                "FROM sales s " +
                "JOIN sales_items si ON s.sale_id = si.sale_id " +
                "JOIN items i ON si.item_id = i.item_id " +
                "GROUP BY s.sale_id " +
                "ORDER BY s.sale_date DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            System.out.println("=== Sales Records ===");
            System.out.printf("%-7s %-20s %-15s %-12s %-14s %s\n",
                    "Sale ID", "Customer Name", "Phone No", "Sale Date", "Total Amount", "Items Sold");

            while (rs.next()) {
                int saleId = rs.getInt("sale_id");
                String customerName = rs.getString("customer_name");
                String phoneNo = rs.getString("phone_no");
                String saleDate = rs.getString("sale_date");
                double totalAmount = rs.getDouble("total_amount");
                String itemsSold = rs.getString("items_sold");

                System.out.printf("%-7d %-20s %-15s %-12s %-14.2f %s\n",
                        saleId, customerName, phoneNo, saleDate, totalAmount, itemsSold);
            }
        } catch (SQLException e) {
            System.out.println("Error viewing sales records: " + e.getMessage());
        }
    }
}
