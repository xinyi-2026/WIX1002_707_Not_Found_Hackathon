public class OrderManager {

    private Order[] orders;
    private OrderItem[] orderItems;

    private int orderCount;
    private int orderItemCount;

    public OrderManager() {
        orders = new Order[100];
        orderItems = new OrderItem[300];

        orderCount = 0;
        orderItemCount = 0;
    }

    public boolean addOrder(Order order) {

        if (orderCount >= orders.length) {
            return false;
        }

        if (searchOrder(order.getOrderID()) != null) {
            return false;
        }

        orders[orderCount] = order;
        orderCount++;

        return true;
    }

    public boolean addOrderItem(OrderItem item) {

        if (orderItemCount >= orderItems.length) {
            return false;
        }

        orderItems[orderItemCount] = item;
        orderItemCount++;

        return true;
    }

    public Order searchOrder(String orderID) {

        for (int i = 0; i < orderCount; i++) {

            if (orders[i].getOrderID().equals(orderID)) {
                return orders[i];
            }
        }

        return null;
    }

    public boolean updateOrderStatus(String orderID, String newStatus) {

        Order order = searchOrder(orderID);

        if (order == null) {
            return false;
        }

        order.setStatus(newStatus);
        return true;
    }

    public void loadOrders(FileManager fileManager) {
        orderCount = fileManager.loadOrders(orders);
    }

    public void loadOrderItems(FileManager fileManager) {
        orderItemCount = fileManager.loadOrderItems(orderItems);
    }

    public void saveOrders(FileManager fileManager) {
        fileManager.saveOrders(orders, orderCount);
    }

    public void saveOrderItems(FileManager fileManager) {
        fileManager.saveOrderItems(orderItems, orderItemCount);
    }

    public void displayOrders() {

        for (int i = 0; i < orderCount; i++) {

            System.out.println("Order ID: "+ orders[i].getOrderID());
            System.out.println("User ID: "+ orders[i].getUserID());
            System.out.println("Date: "+ orders[i].getOrderDate());
            System.out.println("Amount: RM"+ orders[i].getTotalAmount());
            System.out.println("Status: "+ orders[i].getStatus());
            System.out.println("----------------");
        }
    }

    public int getOrderCount() {
        return orderCount;
    }

    public Order[] getOrders() {
        return orders;
    }

    public OrderItem[] getOrderItems() {
        return orderItems;
    }

    public int getOrderItemCount() {
        return orderItemCount;
    }
}