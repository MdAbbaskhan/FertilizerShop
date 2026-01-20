import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ViewItems {

    public void viewAllItems() {
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            String sql = "SELECT item_id, item_name, item_no_of_packs, item_size, intake_date, expiry_date, item_price FROM items ORDER BY item_id";
            ResultSet rs = stmt.executeQuery(sql);

            System.out.println("=== Available Items ===");
            System.out.printf("%-5s %-20s %-15s %-10s %-12s %-12s %-8s\n",
                    "ID", "Name", "No of Packs", "Size", "Intake Date", "Expiry Date", "Price");

            while (rs.next()) {
                System.out.printf("%-5d %-20s %-15s %-10s %-12s %-12s %-8.2f\n",
                        rs.getInt("item_id"),
                        rs.getString("item_name"),
                        rs.getString("item_no_of_packs"),
                        rs.getString("item_size"),
                        rs.getString("intake_date"),
                        rs.getString("expiry_date"),
                        rs.getDouble("item_price"));
            }

        } catch (SQLException e) {
            System.out.println("Error viewing items: " + e.getMessage());
        }
    }
}
