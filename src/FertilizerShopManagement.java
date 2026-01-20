import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.text.ParseException;
import java.text.SimpleDateFormat;

public class FertilizerShopManagement {

    private static final String URL = "jdbc:mysql://localhost:3306/fertilizershop";
    private static final String USER = "root";
    private static final String PASSWORD = "7867"; // 🔁 Change to your MySQL password

    // Utility class for database connection
    static class DBConnection {
        public static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        }
    }

    // Class for handling item insertion
    static class InsertItems {

        public void insertItem(Scanner scanner, JTextArea outputArea) {
            try (Connection conn = DBConnection.getConnection()) {
                outputArea.append("Enter item name: ");
                String itemName = scanner.nextLine();

                outputArea.append("Enter number of packs (e.g., '10 packs'): ");
                String noOfPacks = scanner.nextLine();

                outputArea.append("Enter item size (e.g., '5 kg'): ");
                String itemSize = scanner.nextLine();

                outputArea.append("Enter intake date (YYYY-MM-DD): ");
                String intakeDate = scanner.nextLine();

                outputArea.append("Enter expiry date (YYYY-MM-DD): ");
                String expiryDate = scanner.nextLine();

                outputArea.append("Enter item price: ");
                String priceStr = scanner.nextLine();
                double itemPrice;
                try {
                    itemPrice = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    outputArea.append("Invalid price format.\n");
                    return;
                }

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
                        outputArea.append("Item inserted successfully.\n");
                    } else {
                        outputArea.append("Failed to insert item.\n");
                    }
                }
            } catch (SQLException e) {
                outputArea.append("Error inserting item: " + e.getMessage() + "\n");
            }
        }
    }

    // Class for viewing items
    static class ViewItems {
        public void viewAllItems(JTextArea outputArea) {
            try (Connection conn = DBConnection.getConnection();
                 Statement stmt = conn.createStatement()) {
                String sql = "SELECT item_id, item_name, item_no_of_packs, item_size, intake_date, expiry_date, item_price FROM items ORDER BY item_id";
                ResultSet rs = stmt.executeQuery(sql);

                outputArea.append("=== Available Items ===\n");
                outputArea.append(String.format("%-5s %-20s %-15s %-10s %-12s %-12s %-8s\n",
                        "ID", "Name", "No of Packs", "Size", "Intake Date", "Expiry Date", "Price"));

                while (rs.next()) {
                    outputArea.append(String.format("%-5d %-20s %-15s %-10s %-12s %-12s %-8.2f\n",
                            rs.getInt("item_id"),
                            rs.getString("item_name"),
                            rs.getString("item_no_of_packs"),
                            rs.getString("item_size"),
                            rs.getString("intake_date"),
                            rs.getString("expiry_date"),
                            rs.getDouble("item_price")));
                }
            } catch (SQLException e) {
                outputArea.append("Error viewing items: " + e.getMessage() + "\n");
            }
        }
    }

    // Class for recording sales
    static class Sales {

        public void recordSale(Scanner scanner, JTextArea outputArea) {
            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);

                outputArea.append("Enter customer name: ");
                String customerName = scanner.nextLine();

                outputArea.append("Enter phone number: ");
                String phoneNo = scanner.nextLine();

                outputArea.append("Enter sale date (YYYY-MM-DD): ");
                String saleDate = scanner.nextLine();

                Map<Integer, Integer> itemsToBuy = new HashMap<>();
                double totalAmount = 0;

                outputArea.append("Enter items to be sold. Leave item ID blank to finish:\n");
                while (true) {
                    outputArea.append("Enter item ID (or press Enter to finish): ");
                    String itemIdInput = scanner.nextLine().trim();
                    if (itemIdInput.isEmpty()) {
                        break; // finish input
                    }
                    int itemId;

                    try {
                        itemId = Integer.parseInt(itemIdInput);
                        if (itemId <= 0) {
                            outputArea.append("Item ID must be a positive integer.\n");
                            continue;
                        }
                    } catch (NumberFormatException e) {
                        outputArea.append("Invalid item ID. Please enter a valid integer.\n");
                        continue;
                    }

                    outputArea.append("Enter quantity: ");
                    String quantityInput = scanner.nextLine().trim();
                    int quantity;

                    try {
                        quantity = Integer.parseInt(quantityInput);
                        if (quantity <= 0) {
                            outputArea.append("Quantity must be a positive integer.\n");
                            continue;
                        }
                    } catch (NumberFormatException e) {
                        outputArea.append("Invalid quantity. Please enter a valid integer.\n");
                        continue;
                    }

                    double price = getItemPrice(conn, itemId);
                    if (price < 0) {
                        outputArea.append("Item ID not found: " + itemId + "\n");
                        continue;
                    }

                    itemsToBuy.put(itemId, quantity);
                    totalAmount += price * quantity;
                }

                if (itemsToBuy.isEmpty()) {
                    outputArea.append("No items entered, sale aborted.\n");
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
                            outputArea.append(String.format("Sale recorded successfully. Total amount: %.2f\n", totalAmount));
                        } else {
                            throw new SQLException("Creating sale failed, no ID obtained.");
                        }
                    }
                } catch (SQLException ex) {
                    conn.rollback();
                    outputArea.append("Error recording sale: " + ex.getMessage() + "\n");
                }

            } catch (SQLException e) {
                outputArea.append("Database error during sale: " + e.getMessage() + "\n");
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

    // Class for viewing sales records
    static class SalesRecord {
        public void viewSalesRecords(JTextArea outputArea) {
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

                outputArea.append("=== Sales Records ===\n");
                outputArea.append(String.format("%-7s %-20s %-15s %-12s %-14s %s\n",
                        "Sale ID", "Customer Name", "Phone No", "Sale Date", "Total Amount", "Items Sold"));

                while (rs.next()) {
                    int saleId = rs.getInt("sale_id");
                    String customerName = rs.getString("customer_name");
                    String phoneNo = rs.getString("phone_no");
                    String saleDate = rs.getString("sale_date");
                    double totalAmount = rs.getDouble("total_amount");
                    String itemsSold = rs.getString("items_sold");

                    outputArea.append(String.format("%-7d %-20s %-15s %-12s %-14.2f %s\n",
                            saleId, customerName, phoneNo, saleDate, totalAmount, itemsSold));
                }
            } catch (SQLException e) {
                outputArea.append("Error viewing sales records: " + e.getMessage() + "\n");
            }
        }
    }

    // Class for shop manager summary
    static class ShopManager {

        public void showSummary(JTextArea outputArea) {
            try (Connection conn = DBConnection.getConnection()) {
                int totalItems = getTotalItems(conn);
                int totalQuantity = getTotalQuantity(conn);
                double averagePrice = getAveragePrice(conn);

                outputArea.append("=== Shop Manager Summary ===\n");
                outputArea.append("Total distinct items: " + totalItems + "\n");
                outputArea.append("Total quantity of all items: " + totalQuantity + "\n");
                outputArea.append(String.format("Average item price: %.2f\n", averagePrice));

            } catch (SQLException e) {
                outputArea.append("Error fetching shop summary: " + e.getMessage() + "\n");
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

    // Main class for the Swing application
    public static class Main {

        public static void main(String[] args) {
            SwingUtilities.invokeLater(() -> {
                createAndShowGUI();
            });
        }

        private static void createAndShowGUI() {
            // Create the main frame
            JFrame frame = new JFrame("Fertilizer Shop Management System");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);

            // Create the main panel with BorderLayout
            JPanel mainPanel = new JPanel(new BorderLayout());

            // Create the text area for output
            JTextArea outputArea = new JTextArea();
            outputArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(outputArea);
            mainPanel.add(scrollPane, BorderLayout.CENTER);

            // Create the button panel with GridLayout
            JPanel buttonPanel = new JPanel(new GridLayout(6, 1, 10, 10)); // 6 rows, 1 column, hgap=10, vgap=10
            buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20)); // Add some padding

            // Create the buttons
            JButton insertItemsButton = new JButton("Insert Items");
            JButton viewItemsButton = new JButton("View Items");
            JButton recordSaleButton = new JButton("Record a Sale");
            JButton viewSalesRecordsButton = new JButton("View Sales Records");
            JButton shopManagerSummaryButton = new JButton("Shop Manager Summary");
            JButton exitButton = new JButton("Exit");

            // Add buttons to the button panel
            buttonPanel.add(insertItemsButton);
            buttonPanel.add(viewItemsButton);
            buttonPanel.add(recordSaleButton);
            buttonPanel.add(viewSalesRecordsButton);
            buttonPanel.add(shopManagerSummaryButton);
            buttonPanel.add(exitButton);

            // Add the button panel to the main panel
            mainPanel.add(buttonPanel, BorderLayout.WEST);

            // Add action listeners to the buttons
            InsertItems insertItems = new InsertItems();
            ViewItems viewItems = new ViewItems();
            Sales sales = new Sales();
            SalesRecord salesRecord = new SalesRecord();
            ShopManager shopManager = new ShopManager();
            Scanner scanner = new Scanner(System.in); // Use the same scanner

            insertItemsButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    outputArea.setText(""); // Clear the output area
                    insertItems.insertItem(scanner, outputArea);
                }
            });

            viewItemsButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    outputArea.setText(""); // Clear the output area
                    viewItems.viewAllItems(outputArea);
                }
            });

            recordSaleButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    outputArea.setText(""); // Clear the output area
                    sales.recordSale(scanner, outputArea);
                }
            });

            viewSalesRecordsButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    outputArea.setText(""); // Clear the output area
                    salesRecord.viewSalesRecords(outputArea);
                }
            });

            shopManagerSummaryButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    outputArea.setText(""); // Clear the output area
                    shopManager.showSummary(outputArea);
                }
            });

            exitButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    System.out.println("Exiting... Goodbye!");
                    scanner.close();
                    System.exit(0);
                }
            });

            // Set the frame's content pane and make it visible
            frame.setContentPane(mainPanel);
            frame.setVisible(true);
        }
    }
}

