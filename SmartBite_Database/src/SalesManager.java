public class SalesManager {

    private SalesRecord[] salesRecords;
    private int salesCount;

    public SalesManager() {
        salesRecords = new SalesRecord[100];
        salesCount = 0;
    }

    public void calculateSales(OrderManager orderManager, FoodManager foodManager) {

        salesCount = 0;

        Order[] orders = orderManager.getOrders();
        OrderItem[] items = orderManager.getOrderItems();

        int orderCount = orderManager.getOrderCount();
        int itemCount = orderManager.getOrderItemCount();

        for (int i = 0; i < itemCount; i++) {

            OrderItem item = items[i];

            if (item == null) {
                continue;
            }

            boolean completed = false;

            for (int j = 0; j < orderCount; j++) {

                if (orders[j] != null && orders[j].getOrderID().equals(item.getOrderID()) && orders[j].getStatus().equalsIgnoreCase("Completed")) {

                    completed = true;
                    break;
                }
            }

            if (!completed) {
                continue;
            }

            Food food = foodManager.searchFood(item.getFoodID());

            if (food == null) {
                continue;
            }

            int index = -1;

            for (int j = 0; j < salesCount; j++) {

                if (salesRecords[j].getFoodID().equals(item.getFoodID())) {
                    index = j;
                    break;
                }
            }

            if (index == -1 && salesCount < salesRecords.length) {

                salesRecords[salesCount] = new SalesRecord(
                        item.getFoodID(),
                        food.getFoodName(),
                        item.getQuantity(),
                        item.getSubtotal()
                );

                salesCount++;

            } else if (index != -1) {

                SalesRecord old = salesRecords[index];

                salesRecords[index] = new SalesRecord(
                        old.getFoodID(),
                        old.getFoodName(),
                        old.getQuantitySold() + item.getQuantity(),
                        old.getTotalRevenue() + item.getSubtotal()
                );
            }
        }
    }

    public void displaySales() {

        double totalRevenue = 0;

        for (int i = 0; i < salesCount; i++) {

            SalesRecord record = salesRecords[i];

            System.out.println("Food: " + record.getFoodName());
            System.out.println("Quantity Sold: " + record.getQuantitySold());
            System.out.println("Revenue: RM" + record.getTotalRevenue());

            totalRevenue += record.getTotalRevenue();

            System.out.println("----------------");
        }

        System.out.println("Total Revenue: RM" + totalRevenue);
    }

    public void saveSales(FileManager fileManager) {
        fileManager.saveSales(salesRecords, salesCount);
    }

    public int getSalesCount() {
        return salesCount;
    }
}