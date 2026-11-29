package model.order;

import model.exceptions.InvalidOrderException;

public class OrderManager {

    private Order[] orders;
    private int count;
    private int nextOrderNumber;

    public OrderManager(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!");
        }

        orders = new Order[capacity];
        count = 0;
        nextOrderNumber = 1;
    }

    
    public Order createOrder(String userId, Cart cart,
                             String pickupSlotId)
            throws InvalidOrderException {

        String orderId = String.format("ORD%03d", nextOrderNumber);

        return createOrder(
                orderId, userId, cart, pickupSlotId
        );
    }

    public Order createOrder(String orderId, String userId,
                             Cart cart, String pickupSlotId)
            throws InvalidOrderException {
        return createOrder(orderId, userId, cart, pickupSlotId,
                cart == null ? 0 : cart.getTotal());
    }

    public Order createOrder(String orderId, String userId,
                             Cart cart, String pickupSlotId,
                             double finalTotal)
            throws InvalidOrderException {

        if (orderId == null || orderId.trim().isEmpty()) {
            throw new InvalidOrderException("Invalid order ID!");
        }

        if (getOrder(orderId) != null) {
            throw new InvalidOrderException("Order already exists!");
        }

        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidOrderException("Invalid user ID!");
        }

        if (cart == null || cart.getCount() == 0) {
            throw new InvalidOrderException("Cart is empty!");
        }

        if (pickupSlotId == null || pickupSlotId.trim().isEmpty()) {
            throw new InvalidOrderException("Invalid pickup slot!");
        }

        if (count >= orders.length) {
            throw new InvalidOrderException("Order list is full!");
        }

        OrderItem[] items = new OrderItem[cart.getCount()];

        for (int i = 0; i < cart.getCount(); i++) {

            OrderItem cartItem = cart.getItem(i);

            items[i] = new OrderItem(
                    cartItem.getFood(),
                    cartItem.getQuantity(),
                    cartItem.getCustomization(),
                    cartItem.getAddOnPrice()
            );
        }

        Order order = new Order(
                orderId,
                userId,
                items,
                cart.getCount(),
                pickupSlotId,
                finalTotal
        );

        orders[count] = order;
        count++;
        nextOrderNumber++;

        return order;
    }


    public Order getOrder(String orderId) {

        if (orderId == null || orderId.trim().isEmpty()) {
            return null;
        }

        String id = orderId.trim();

        for (int i = 0; i < count; i++) {

            if (orders[i].getOrderId()
                    .equalsIgnoreCase(id)) {
                return orders[i];
            }
        }

        return null;
    }

    public boolean updateOrderStatus(String orderId, String newStatus)
            throws InvalidOrderException {

        Order order = getOrder(orderId);

        if (order == null) {
            throw new InvalidOrderException("Order not found!");
        }

        if (newStatus == null || newStatus.trim().isEmpty()) {
            throw new InvalidOrderException("Invalid order status!");
        }

        String status = newStatus.trim();

        if (!status.equalsIgnoreCase("Pending")
                && !status.equalsIgnoreCase("Confirmed")
                && !status.equalsIgnoreCase("Preparing")
                && !status.equalsIgnoreCase("Ready for Pickup")
                && !status.equalsIgnoreCase("Completed")
                && !status.equalsIgnoreCase("Cancelled")) {

            throw new InvalidOrderException("Invalid order status!");
        }

        if (order.getStatus().equalsIgnoreCase("Completed")
        || order.getStatus().equalsIgnoreCase("Cancelled")) {
            throw new InvalidOrderException(
                    "Order is already finished!");
        }

        order.setStatus(status);

        return true;
    }

    public boolean cancelOrder(String orderId)
            throws InvalidOrderException {

        return updateOrderStatus(orderId, "Cancelled");
    }

    public int getCount() {
        return count;
    }
    
    public void removeOrder(String orderId) {

        if (orderId == null || orderId.trim().isEmpty()) {
            return;
        }

        for (int i = 0; i < count; i++) {

            if (orders[i].getOrderId().equals(orderId)) {

                for (int j = i; j < count - 1; j++) {
                    orders[j] = orders[j + 1];
                }

                orders[count - 1] = null;
                count--;


                 return;
            }
        }
    }

    // Add an order loaded from a file
    public boolean addLoadedOrder(Order order)
            throws InvalidOrderException {

        if (order == null) {
            throw new InvalidOrderException("Order cannot be null!");
        }

        if (count >= orders.length) {
            throw new InvalidOrderException("Order list is full!");
        }

        if (getOrder(order.getOrderId()) != null) {
            throw new InvalidOrderException("Duplicate order ID!");
        }

        orders[count] = order;
        count++;

        // Update the next order number
        String orderId = order.getOrderId();

        if (orderId != null && orderId.trim().startsWith("ORD")) {

            orderId = orderId.trim();

            try {
                int number = Integer.parseInt(
                        orderId.substring(3)
                );

                if (number >= nextOrderNumber) {
                    nextOrderNumber = number + 1;
                }

            } catch (NumberFormatException e) {
                // Ignore invalid order number format
            }
        }

        return true;
    }

    public void displayAllOrders() {

        System.out.println("===== ALL ORDERS =====");

        for (int i = 0; i < count; i++) {
            orders[i].displayOrder();
            System.out.println("=========================");
        }
    }
    
    public Order getOrder(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return orders[index];
    }
}