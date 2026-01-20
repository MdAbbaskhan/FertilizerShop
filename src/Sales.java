import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class Sales {

    public void recordSale(Scanner scanner) {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            System.out.print("Enter customer name: ");
            String customerName = scanner.nextLine();

            System.out.print("Enter phone number: ");
            String phoneNo = scanner.nextLine();

            System.out.print("Enter sale date (YYYY-MM-DD): ");
            String saleDate = scanner.nextLine();

            Map<Integer, Integer> itemsToBuy = new HashMap<>();
            double totalAmount = 0;

            System.out.println("Enter items to be sold. Leave item ID blank to finish:");

            while (true) {
                System.out.print("Enter item ID (or press Enter to finish): ");
                String itemIdInput = scanner.nextLine().trim();
                if (itemIdInput.isEmpty()) {
                    break; // finish input
                }
                int itemId;

                try {
                    itemId = Integer.parseInt(itemIdInput);
                    if (itemId <= 0) {
                        System.out.println("Item ID must be a positive integer.");
                        continue;
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Invalid item ID. Please enter a valid integer.");
                    continue;
                }

                System.out.print("Enter quantity: ");
                String quantityInput = scanner.nextLine().trim();
                int quantity;

                try {
                    quantity = Integer.parseInt(quantityInput);
                    if (quantity <= 0) {
                        System.out.println("Quantity must be a positive integer.");
                        continue;
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Invalid quantity. Please enter a valid integer.");
                    continue;
                }

                double price = getItemPrice(conn, itemId);
                if (price < 0) {
                    System.out.println("Item ID not found: " + itemId);
                    continue;
                }

                itemsToBuy.put(itemId, quantity);
                totalAmount += price * quantity;
            }

            if (itemsToBuy.isEmpty()) {
                System.out.println("No items entered, sale aborted.");
                return;
            }

            String insertSaleSQL = "INSERT INTO sales (customer_name, phone_no, sale_date, total_amount) VALUES (?, ?, ?, ?)";
            try (PreparedStatement saleStmt = conn.prepareStatement(insertSaleSQL, Statement.RETURN_GENERATED_KEYS)) {
                saleStmt.setString(1, customerName);
                saleStmt.setString(2, phoneNo);
                saleStmt.setString(3, saleDate);
                saleStmt.setDouble(4, totalAmount);

                int affectedRows = saleStmt.executeUpdate();

                if (affectedRows == 0) {
                    throw new SQLException("Creating sale failed, no rows affected.");
                }

                try (ResultSet generatedKeys = saleStmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int saleId = generatedKeys.getInt(1);

                        String insertSaleItemsSQL = "INSERT INTO sales_items (sale_id, item_id, quantity) VALUES (?, ?, ?)";
                        try (PreparedStatement saleItemStmt = conn.prepareStatement(insertSaleItemsSQL)) {
                            for (Map.Entry<Integer, Integer> entry : itemsToBuy.entrySet()) {
                                saleItemStmt.setInt(1, saleId);
                                saleItemStmt.setInt(2, entry.getKey());
                                saleItemStmt.setInt(3, entry.getValue());
                                saleItemStmt.addBatch();
                            }
                            saleItemStmt.executeBatch();
                        }
                        conn.commit();
                        System.out.printf("Sale recorded successfully. Total amount: %.2f\n", totalAmount);
                    } else {
                        throw new SQLException("Creating sale failed, no ID obtained.");
                    }
                }
            } catch (SQLException ex) {
                conn.rollback();
                System.out.println("Error recording sale: " + ex.getMessage());
            }

        } catch (SQLException e) {
            System.out.println("Database error during sale: " + e.getMessage());
        }
    }

    private double getItemPrice(Connection conn, int itemId) throws SQLException {
        String sql = "SELECT item_price FROM items WHERE item_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("item_price");
                } else {
                    return -1;
                }
            }
        }
    }
}
