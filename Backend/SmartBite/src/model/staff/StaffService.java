package model.staff;

import model.food.FoodManager;
import model.inventory.IngredientManager;
import model.order.OrderManager;
import model.exceptions.InvalidFoodException;
import model.exceptions.InvalidOrderException;

public class StaffService {

    private FoodManager foodManager;
    private IngredientManager ingredientManager;
    private OrderManager orderManager;

    public StaffService(FoodManager foodManager,
                    IngredientManager ingredientManager,
                    OrderManager orderManager) {

        if (foodManager == null
                || ingredientManager == null
                || orderManager == null) {

            throw new IllegalArgumentException(
                    "Managers cannot be null!"
            );
        }

        this.foodManager = foodManager;
        this.ingredientManager = ingredientManager;
        this.orderManager = orderManager;
    }

    // View all customer orders
    public void viewAllOrders() {
        orderManager.displayAllOrders();
    }

    // Update an order's status
    public boolean updateOrderStatus(String orderId, String status)
        throws InvalidFoodException, InvalidOrderException {

        return orderManager.updateOrderStatus(orderId, status);
    }

    // Update food availability
    public boolean updateFoodAvailability(String foodId, boolean available)
            throws InvalidFoodException {

        return foodManager.updateAvailability(foodId, available);
    }

    // View all inventory ingredients
    public void viewInventory() {
        System.out.println("===== INVENTORY INFORMATION =====");
        ingredientManager.displayAllIngredients();
    }

    public void viewLowStockIngredients() {
        System.out.println("===== LOW STOCK INGREDIENTS =====");
        ingredientManager.displayLowStockIngredients();
    }
}