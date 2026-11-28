package model.queue;

import model.order.Order;
import model.order.OrderItem;
import model.order.Cart;
import model.food.Food;
import model.order.OrderManager;
import model.exceptions.InvalidQueueException;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidOrderException;

public class OrderQueueTest {

    public static void main(String[] args)
        throws InvalidCartException, InvalidOrderException {

        OrderManager orderManager = new OrderManager(10);
        OrderQueue queue = new OrderQueue(10);

        try {

            Food chickenRice = new Food(
                    "F001",
                    "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice",
                    8.90,
                    true
            );

            Cart cart1 = new Cart(5);
            cart1.addItem(chickenRice, 1, "Regular", 0);

            Cart cart2 = new Cart(5);
            cart2.addItem(chickenRice, 2, "Extra rice", 1.50);

            Cart cart3 = new Cart(5);
            cart3.addItem(chickenRice, 1, "Add egg", 1.00);

            System.out.println("===== TEST 1: CREATE ORDERS =====");

            Order order1 = orderManager.createOrder(
                    "U001", cart1, "P001");

            Order order2 = orderManager.createOrder(
                    "U002", cart2, "P001");

            Order order3 = orderManager.createOrder(
                    "U003", cart3, "P002");

            System.out.println("Created: " + order1.getOrderId());
            System.out.println("Created: " + order2.getOrderId());
            System.out.println("Created: " + order3.getOrderId());

            System.out.println("\n===== TEST 2: ADD ORDERS TO QUEUE =====");

            queue.enqueue(order1);
            queue.enqueue(order2);
            queue.enqueue(order3);

            System.out.println("Orders added successfully!");
            System.out.println("Pending orders: " + queue.getCount());

            System.out.println("\n===== TEST 3: DISPLAY QUEUE =====");

            queue.displayQueue();

            System.out.println("\n===== TEST 4: VIEW NEXT ORDER =====");

            System.out.println("Next order: "
                    + queue.peek().getOrderId());

            System.out.println("\n===== TEST 5: PROCESS NEXT ORDER =====");

            Order processedOrder = queue.dequeue();

            System.out.println("Processed order: "
                    + processedOrder.getOrderId());

            System.out.println("Remaining orders: "
                    + queue.getCount());

            System.out.println("\n===== TEST 6: CHECK FIFO =====");

            System.out.println("Next order: "
                    + queue.peek().getOrderId());

            System.out.println("\n===== TEST 7: DISPLAY REMAINING QUEUE =====");

            queue.displayQueue();

        } catch (InvalidQueueException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}