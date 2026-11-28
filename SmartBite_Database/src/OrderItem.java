public class OrderItem {

    private String orderItemID;
    private String orderID;
    private String foodID;
    private int quantity;
    private double unitPrice;
    private double subtotal;

    public OrderItem(String orderItemID, String orderID, String foodID, int quantity, double unitPrice, double subtotal) {

        this.orderItemID = orderItemID;
        this.orderID = orderID;
        this.foodID = foodID;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public String getOrderItemID() {
        return orderItemID;
    }

    public String getOrderID() {
        return orderID;
    }

    public String getFoodID() {
        return foodID;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double getSubtotal() {
        return subtotal;
    }
}