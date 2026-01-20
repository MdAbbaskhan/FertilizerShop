import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        InsertItems insertItems = new InsertItems();
        ViewItems viewItems = new ViewItems();
        Sales sales = new Sales();
        SalesRecord salesRecord = new SalesRecord();
        ShopManager shopManager = new ShopManager();

        while (true) {
            System.out.println("\n=== Fertilizer Shop Management System ===");
            System.out.println("1. Insert Items");
            System.out.println("2. View Items");
            System.out.println("3. Record a Sale");
            System.out.println("4. View Sales Records");
            System.out.println("5. Shop Manager Summary");
            System.out.println("6. Exit");
            System.out.print("Select option: ");

            String option = scanner.nextLine();

            switch (option) {
                case "1":
                    insertItems.insertItem(scanner);
                    break;
                case "2":
                    viewItems.viewAllItems();
                    break;
                case "3":
                    sales.recordSale(scanner);
                    break;
                case "4":
                    salesRecord.viewSalesRecords();
                    break;
                case "5":
                    shopManager.showSummary();
                    break;
                case "6":
                    System.out.println("Exiting... Goodbye!");
                    scanner.close();
                    System.exit(0);
                    break;
                default:
                    System.out.println("Invalid option, please try again.");
                    break;
            }
        }
    }
}
