public class Main {

    public static void main(String[] args) {

        // Create objects
        FileManager fileManager = new FileManager();

        UserManager userManager = new UserManager();
        FoodManager foodManager = new FoodManager();
        OrderManager orderManager = new OrderManager();
        SalesManager salesManager = new SalesManager();

        // 1. LOAD DATA FROM TXT FILES

        userManager.loadUsers(fileManager);
        foodManager.loadFoods(fileManager);
        orderManager.loadOrders(fileManager);
        orderManager.loadOrderItems(fileManager);

        System.out.println("All data loaded!");

        // 2. DISPLAY FOOD MENU

        System.out.println("\n===== FOOD MENU =====");
        foodManager.displayFoods();

        // 3. DISPLAY ORDERS

        System.out.println("\n===== ORDERS =====");
        orderManager.displayOrders();

        // 4. CALCULATE SALES

        salesManager.calculateSales(orderManager, foodManager);

        System.out.println("\n===== SALES REPORT =====");
        salesManager.displaySales();

        // 5. SAVE SALES DATA

        salesManager.saveSales(fileManager);

        System.out.println("\nSales data saved!");

        System.out.println("\nSmartBite system finished.");
    }
}