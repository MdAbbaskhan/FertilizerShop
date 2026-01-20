import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Scanner;

public class InsertItems {

    public void insertItem(Scanner scanner) {
        try (Connection conn = DBConnection.getConnection()) {
            System.out.print("Enter item name: ");
            String itemName = scanner.nextLine();

            System.out.print("Enter number of packs (e.g., '10 packs'): ");
            String noOfPacks = scanner.nextLine();

            System.out.print("Enter item size (e.g., '5 kg'): ");
            String itemSize = scanner.nextLine();

            System.out.print("Enter intake date (YYYY-MM-DD): ");
            String intakeDate = scanner.nextLine();

            System.out.print("Enter expiry date (YYYY-MM-DD): ");
            String expiryDate = scanner.nextLine();

            System.out.print("Enter item price: ");
            double itemPrice = Double.parseDouble(scanner.nextLine());

            String sql = "INSERT INTO items(item_name, item_no_of_packs, item_size, intake_date, expiry_date, item_price) VALUES (?, ?, ?, ?, ?, ?)";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, itemName);
                pstmt.setString(2, noOfPacks);
                pstmt.setString(3, itemSize);
                pstmt.setString(4, intakeDate);
                pstmt.setString(5, expiryDate);
                pstmt.setDouble(6, itemPrice);

                int rowsInserted = pstmt.executeUpdate();

                if (rowsInserted > 0) {
                    System.out.println("Item inserted successfully.");
                } else {
                    System.out.println("Failed to insert item.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error inserting item: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid price format.");
        }
    }
}