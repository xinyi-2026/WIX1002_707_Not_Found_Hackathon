package model.staff;

import model.food.Food;
import model.food.FoodManager;
import model.inventory.Ingredient;
import model.inventory.IngredientManager;
import model.order.Cart;
import model.order.Order;
import model.order.OrderManager;
import model.exceptions.InvalidFoodException;
import model.exceptions.InvalidIngredientException;
import model.exceptions.DuplicateFoodException;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidOrderException;

public class StaffServiceTest {

    public static void main(String[] args)
        throws InvalidCartException, InvalidOrderException {

        FoodManager foodManager = new FoodManager(10);
        IngredientManager ingredientManager =
                new IngredientManager(10);
        OrderManager orderManager = new OrderManager(10);

        try {

            // Prepare sample food
            Food chickenRice = new Food(
                    "F001",
                    "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice",
                    8.90,
                    true
            );

            foodManager.addFood(chickenRice);

            // Prepare sample inventory
            ingredientManager.addIngredient(
                    new Ingredient("I001", "Rice", 20, "kg", 5)
            );

            ingredientManager.addIngredient(
                    new Ingredient("I002", "Chicken", 2, "kg", 5)
            );

            // Prepare sample order
            Cart cart = new Cart(5);
            cart.addItem(chickenRice, 2, "Regular", 0);

            Order order = orderManager.createOrder(
                    "U001", cart, "P001"
            );

            // Create staff service
            StaffService staffService = new StaffService(
                    foodManager,
                    ingredientManager,
                    orderManager
            );

            System.out.println("===== TEST 1: VIEW ALL ORDERS =====");

            staffService.viewAllOrders();

            System.out.println("\n===== TEST 2: UPDATE ORDER STATUS =====");

            staffService.updateOrderStatus(
                    order.getOrderId(), "Preparing"
            );

            System.out.println("Order status updated!");
            System.out.println("New status: " + order.getStatus());

            System.out.println("\n===== TEST 3: UPDATE FOOD AVAILABILITY =====");

            staffService.updateFoodAvailability("F001", false);

            System.out.println("Food availability updated!");
            System.out.println("Available: " + foodManager.searchFoodById("F001").isAvailable());

            System.out.println("\n===== TEST 4: VIEW INVENTORY =====");

            staffService.viewInventory();

            System.out.println("\n===== TEST 5: VIEW LOW STOCK =====");

            staffService.viewLowStockIngredients();

        } catch (InvalidFoodException | InvalidIngredientException | DuplicateFoodException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}