
package model.report;

import model.order.Order;
import model.order.OrderManager;

public class SalesReport {

    private OrderManager orderManager;

    public SalesReport(OrderManager orderManager) {

        if (orderManager == null) {
            throw new IllegalArgumentException(
                    "Order manager cannot be null!"
            );
        }

        this.orderManager = orderManager;
    }

    // Count all orders
    public int getTotalOrders() {
        return orderManager.getCount();
    }

    // Count completed orders
    public int getCompletedOrders() {

        int completed = 0;

        for (int i = 0; i < orderManager.getCount(); i++) {

            Order order = orderManager.getOrder(i);

            if (order != null &&
                    order.getStatus().equalsIgnoreCase("Completed")) {
                completed++;
            }
        }

        return completed;
    }

    // Count cancelled orders
    public int getCancelledOrders() {

        int cancelled = 0;

        for (int i = 0; i < orderManager.getCount(); i++) {

            Order order = orderManager.getOrder(i);

            if (order != null &&
                    order.getStatus().equalsIgnoreCase("Cancelled")) {
                cancelled++;
            }
        }

        return cancelled;
    }

    // Calculate revenue from completed orders only
    public double getTotalRevenue() {

        double revenue = 0;

        for (int i = 0; i < orderManager.getCount(); i++) {

            Order order = orderManager.getOrder(i);

            if (order != null &&
                    order.getStatus().equalsIgnoreCase("Completed")) {

                revenue += order.getTotalAmount();
            }
        }

        return Math.round(revenue * 100.0) / 100.0;
    }

    // Display sales report
    public void displayReport() {

        System.out.println("===== SALES REPORT =====");

        System.out.println(
                "Total Orders: " + getTotalOrders()
        );

        System.out.println(
                "Completed Orders: " + getCompletedOrders()
        );

        System.out.println(
                "Cancelled Orders: " + getCancelledOrders()
        );

        System.out.printf(
                "Total Revenue: RM%.2f%n",
                getTotalRevenue()
        );

        System.out.println("========================");
    }
}
