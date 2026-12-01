package model.order;
import java.time.Instant;

public class Order {

    private String orderId;
    private String userId;
    private OrderItem[] items;
    private int itemCount;
    private String pickupSlotId;
    private double totalAmount;
    private String status;

    private int redeemedPoints;
    private int earnedPoints;
    private String createdAt;

    public Order(String orderId, String userId,
                 OrderItem[] items, int itemCount,
                 String pickupSlotId, double totalAmount) {
        
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order ID cannot be empty!"
            );
        }

        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "User ID cannot be empty!"
            );
        }

        if (pickupSlotId == null || pickupSlotId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Pickup slot ID cannot be empty!"
            );
        }

        if (items == null || itemCount <= 0 || itemCount > items.length) {
            throw new IllegalArgumentException(
                    "Invalid order items!"
            );
        }

        if (totalAmount < 0 || Double.isNaN(totalAmount)
                || Double.isInfinite(totalAmount)) {
            throw new IllegalArgumentException(
                    "Invalid order total!"
            );
        }

        for (int i = 0; i < itemCount; i++) {
            if (items[i] == null) {
                throw new IllegalArgumentException(
                        "Order item cannot be null!"
                );
            }
        }

        this.orderId = orderId.trim();
        this.userId = userId.trim();
        this.items = new OrderItem[itemCount];

        for (int i = 0; i < itemCount; i++) {

            this.items[i] = new OrderItem(
                    items[i].getFood(),
                    items[i].getQuantity(),
                    items[i].getCustomization(),
                    items[i].getAddOnPrice()
            );
        }
        
        this.itemCount = itemCount;
        this.pickupSlotId = pickupSlotId.trim();
        this.totalAmount = totalAmount;
        this.status = "Pending";
        this.createdAt = Instant.now().toString();
    }

    public String getOrderId() {
        return orderId;
    }

    public String getUserId() {
        return userId;
    }

    public OrderItem[] getItems() {

        OrderItem[] copy = new OrderItem[itemCount];

        for (int i = 0; i < itemCount; i++) {

            copy[i] = new OrderItem(
                    items[i].getFood(),
                    items[i].getQuantity(),
                    items[i].getCustomization(),
                    items[i].getAddOnPrice()
            );
        }

        return copy;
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

    public int getRedeemedPoints() {
        return redeemedPoints;
    }

    public void setRedeemedPoints(int redeemedPoints) {
        if (redeemedPoints < 0) {
            throw new IllegalArgumentException(
                    "Redeemed points cannot be negative!");
        }

        this.redeemedPoints = redeemedPoints;
    }

    public int getEarnedPoints() {
        return earnedPoints;
    }
    
    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt == null ? "" : createdAt.trim();
    }

    public void setEarnedPoints(int earnedPoints) {
        if (earnedPoints < 0) {
            throw new IllegalArgumentException(
                    "Earned points cannot be negative!");
        }

        this.earnedPoints = earnedPoints;
    }

    public void setStatus(String status) {

        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order status cannot be empty!"
            );
        }

        String newStatus = status.trim();

        if (!newStatus.equalsIgnoreCase("Pending")
                && !newStatus.equalsIgnoreCase("Confirmed")
                && !newStatus.equalsIgnoreCase("Preparing")
                && !newStatus.equalsIgnoreCase("Ready for Pickup")
                && !newStatus.equalsIgnoreCase("Completed")
                && !newStatus.equalsIgnoreCase("Cancelled")) {

            throw new IllegalArgumentException(
                    "Invalid order status!"
            );
        }

        this.status = newStatus;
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