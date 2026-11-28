
package model.order;

import java.io.IOException;

import model.food.Food;
import model.food.FoodManager;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidOrderException;

public class OrderFileManagerTest {

    public static void main(String[] args) {

        try {

            // Step 1: Create food manager
            FoodManager foodManager = new FoodManager(10);

            foodManager.addFood(
                    new Food(
                            "F001",
                            "Chicken Rice",
                            "Steamed chicken with rice",
                            "Rice",
                            8.90,
                            true
                    )
            );

            foodManager.addFood(
                    new Food(
                            "F002",
                            "Nasi Lemak",
                            "Rice with sambal",
                            "Rice",
                            7.50,
                            true
                    )
            );

            // Step 2: Create original cart
            Cart cart = new Cart(10);

            cart.addItem(
                    foodManager.searchFoodById("F001"),
                    2,
                    "Extra rice, Add egg",
                    2.50
            );
            
            cart.addItem(
                    foodManager.searchFoodById("F002"),
                    1,
                    "Regular",
                    0.00
            );

            // Step 3: Create original order manager
            OrderManager manager = new OrderManager(10);

            Order order = manager.createOrder(
                    "U001",
                    cart,
                    "P001"
            );

            manager.updateOrderStatus(
                    order.getOrderId(),
                    "Preparing"
            );

            // Step 4: Save orders
            OrderFileManager fileManager =
                    new OrderFileManager(
                            "orders.txt",
                            "order_items.txt"
                    );

            System.out.println("===== SAVE ORDERS =====");

            fileManager.saveOrders(manager);

            // Step 5: Create a new empty order manager
            OrderManager newManager = new OrderManager(10);

            // Step 6: Load saved orders
            System.out.println("\n===== LOAD ORDERS =====");

            fileManager.loadOrders(newManager, foodManager);

            // Step 7: Display loaded orders
            System.out.println("\n===== LOADED ORDERS =====");

            newManager.displayAllOrders();

            // Step 8: Check next order ID
            System.out.println("\n===== TEST NEXT ORDER ID =====");

            Cart secondCart = new Cart(10);

            secondCart.addItem(
                    foodManager.searchFoodById("F001"),
                    1,
                    "Regular",
                    0.00
            );

            Order secondOrder = newManager.createOrder(
                    "U002",
                    secondCart,
                    "P002"
            );

            System.out.println(
                    "Next Order ID: " + secondOrder.getOrderId()
            );

        } catch (IOException |
                InvalidFoodException |
                InvalidCartException |
                InvalidOrderException |
                DuplicateFoodException e) {
            
           System.out.println(e.getMessage());
       }
    }
}
