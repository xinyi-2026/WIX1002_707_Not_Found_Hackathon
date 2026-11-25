package model.order;

public class Order {

    private String orderId;
    private String userId;
    private OrderItem[] items;
    private int itemCount;
    private String pickupSlotId;
    private double totalAmount;
    private String status;

    public Order(String orderId, String userId,
                 OrderItem[] items, int itemCount,
                 String pickupSlotId, double totalAmount) {

        this.orderId = orderId;
        this.userId = userId;
        this.items = new OrderItem[itemCount];

        for (int i = 0; i < itemCount; i++) {
            this.items[i] = items[i];
        }

        this.itemCount = itemCount;
        this.pickupSlotId = pickupSlotId;
        this.totalAmount = totalAmount;
        this.status = "Pending";
    }

    public String getOrderId() {
        return orderId;
    }

    public String getUserId() {
        return userId;
    }

    public OrderItem[] getItems() {
        return items;
    }

    public int getItemCount() {
        return itemCount;
    }

    public String getPickupSlotId() {
        return pickupSlotId;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void displayOrder() {

        System.out.println("Order ID: " + orderId);
        System.out.println("User ID: " + userId);
        System.out.println("Pickup Slot: " + pickupSlotId);
        System.out.println("Order Status: " + status);

        System.out.println("===== ORDER ITEMS =====");

        for (int i = 0; i < itemCount; i++) {
            items[i].displayOrderItem();
            System.out.println("-------------------------");
        }

        System.out.println("Total Amount: RM" + totalAmount);
    }
}