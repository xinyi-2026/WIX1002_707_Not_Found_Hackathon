package model.queue;

import model.order.Order;
import model.exceptions.InvalidQueueException;

public class OrderQueue {

    private Order[] queue;
    private int front;
    private int rear;
    private int count;

    public OrderQueue(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Queue capacity must be greater than zero!");
        }

        queue = new Order[capacity];
        front = 0;
        rear = -1;
        count = 0;
    }

    // Add an order to the back of the queue
    public boolean enqueue(Order order)
            throws InvalidQueueException {

        if (order == null) {
            throw new InvalidQueueException("Order cannot be null!");
        }
        
        for (int i = 0; i < count; i++) {

            int index = (front + i) % queue.length;

            if (queue[index].getOrderId()
                    .equalsIgnoreCase(order.getOrderId())) {

                throw new InvalidQueueException(
                        "Order already exists in the queue!"
                );
            }
        }

        if (count >= queue.length) {
            throw new InvalidQueueException("Order queue is full!");
        }

        rear = (rear + 1) % queue.length;
        queue[rear] = order;
        count++;

        return true;
    }

    // Process and remove the first order
    public Order dequeue()
            throws InvalidQueueException {

        if (isEmpty()) {
            throw new InvalidQueueException("Order queue is empty!");
        }

        Order order = queue[front];

        queue[front] = null;
        front = (front + 1) % queue.length;
        count--;

        return order;
    }

    // View the first order without removing it
    public Order peek() {
        if (isEmpty()) {
            return null;
        }

        return queue[front];
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public boolean isFull() {
        return count == queue.length;
    }

    public int getCount() {
        return count;
    }

    // Display all orders from front to rear
    public void displayQueue() {

        System.out.println("===== ORDER QUEUE =====");

        if (isEmpty()) {
            System.out.println("No pending orders!");
            return;
        }

        for (int i = 0; i < count; i++) {

            int index = (front + i) % queue.length;

            System.out.println("-------------------------");
            System.out.println("Queue Position: " + (i + 1));
            System.out.println("Order ID: "
                    + queue[index].getOrderId());
            System.out.println("Customer ID: "
                    + queue[index].getUserId());
            System.out.println("Status: "
                    + queue[index].getStatus());
        }
    }
}