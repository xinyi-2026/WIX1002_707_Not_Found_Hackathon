
package model.report;

import model.food.Food;
import model.order.Cart;
import model.order.Order;
import model.order.OrderManager;
import model.exceptions.InvalidFoodException;

public class SalesReportTest {

    public static void main(String[] args) {

        try {

            OrderManager orderManager = new OrderManager(10);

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
                    "Rice with sambal",
                    "Rice",
                    7.50,
                    true
            );

            // Create first order
            Cart cart1 = new Cart(5);
            cart1.addItem(chickenRice, 2, "Regular", 0);

            Order order1 = orderManager.createOrder(
                    "U001", cart1, "P001"
            );

            orderManager.updateOrderStatus(
                    order1.getOrderId(), "Completed"
            );

            // Create second order
            Cart cart2 = new Cart(5);
            cart2.addItem(nasiLemak, 1, "Regular", 0);

            Order order2 = orderManager.createOrder(
                    "U002", cart2, "P002"
            );

            orderManager.updateOrderStatus(
                    order2.getOrderId(), "Cancelled"
            );

            // Create third order
            Cart cart3 = new Cart(5);
            cart3.addItem(chickenRice, 1, "Regular", 0);

            orderManager.createOrder(
                    "U003", cart3, "P003"
            );

            // Generate report
            SalesReport report = new SalesReport(orderManager);

            report.displayReport();

        } catch (InvalidFoodException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
