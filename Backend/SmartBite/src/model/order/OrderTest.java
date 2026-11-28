package model.order;

import model.food.Food;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidOrderException;

public class OrderTest {

    public static void main(String[] args) {

        OrderManager manager = new OrderManager(20);
        Cart cart = new Cart(10);

        try {

            Food chickenRice = new Food(
                    "F001",
                    "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice",
                    8.90,
                    true
            );

            Food nasiLemak = new Food(
                    "F002",
                    "Nasi Lemak",
                    "Coconut rice with sambal",
                    "Rice",
                    7.50,
                    true
            );

            System.out.println("===== TEST 1: ADD FOOD TO CART =====");

            cart.addItem(chickenRice, 2, "Extra rice", 1.50);
            cart.addItem(nasiLemak, 1, "Regular", 0.00);

            System.out.println("Cart items: " + cart.getCount());
            System.out.println("Cart total: RM" + cart.getTotal());

            System.out.println("\n===== TEST 2: CREATE ORDER =====");

            Order order = manager.createOrder(
                    "U001",
                    cart,
                    "P001"
            );

            System.out.println("Order created successfully!");
            System.out.println("Order ID: " + order.getOrderId());
            System.out.println("Total orders: " + manager.getCount());

            System.out.println("\n===== TEST 3: CHECK ORDER DETAILS =====");

            System.out.println("Customer ID: " + order.getUserId());
            System.out.println("Number of items: " + order.getItemCount());
            System.out.println("Pickup Slot: " + order.getPickupSlotId());
            System.out.println("Total Amount: RM" + order.getTotalAmount());
            System.out.println("Status: " + order.getStatus());

            System.out.println("\n===== TEST 4: SEARCH ORDER =====");

            Order searchedOrder = manager.getOrder("ORD001");

            if (searchedOrder != null) {
                System.out.println("Order found!");
                System.out.println("Order ID: "
                        + searchedOrder.getOrderId());
            }

            System.out.println("\n===== TEST 5: UPDATE ORDER STATUS =====");

            manager.updateOrderStatus("ORD001", "Confirmed");

            System.out.println("New status: "
                    + manager.getOrder("ORD001").getStatus());

            System.out.println("\n===== TEST 6: CANCEL ORDER =====");

            manager.cancelOrder("ORD001");

            System.out.println("Order cancelled successfully!");
            System.out.println("New status: "
                    + manager.getOrder("ORD001").getStatus());

            System.out.println("\n===== TEST 7: DISPLAY ALL ORDERS =====");

            manager.displayAllOrders();

            } catch (InvalidCartException | InvalidOrderException e) {
                System.out.println(e.getMessage());
            }
    }
}