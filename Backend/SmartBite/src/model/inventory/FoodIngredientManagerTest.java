package model.inventory;

import model.food.Food;
import model.food.FoodManager;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;
import model.exceptions.InsufficientStockException;
import model.exceptions.InvalidIngredientException;

public class FoodIngredientManagerTest {

    public static void main(String[] args){

        FoodManager foodManager = new FoodManager(20);
        IngredientManager ingredientManager =
                new IngredientManager(20);

        FoodIngredientManager relationshipManager =
                new FoodIngredientManager(
                        30, foodManager, ingredientManager
                );

        try {
            System.out.println("===== TEST 1: SET UP FOOD =====");

            foodManager.addFood(new Food(
                    "F001", "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice", 8.90, true
            ));

            System.out.println("Food added successfully!");

            System.out.println("\n===== TEST 2: SET UP INGREDIENTS =====");

            ingredientManager.addIngredient(
                    new Ingredient("I001", "Rice", 5.0, "kg", 1.0)
            );

            ingredientManager.addIngredient(
                    new Ingredient("I002", "Chicken", 3.0, "kg", 1.0)
            );
            
            ingredientManager.addIngredient(new Ingredient("I003", "Sugar", 2.0, "kg", 1.0));

            System.out.println("Ingredients added successfully!");

            System.out.println("\n===== TEST 3: ADD RELATIONSHIPS =====");

            relationshipManager.addFoodIngredient(
                    new FoodIngredient("F001", "I001", 0.2)
            );

            relationshipManager.addFoodIngredient(
                    new FoodIngredient("F001", "I002", 0.15)
            );

            System.out.println("Relationships added: "
                    + relationshipManager.getCount());

            System.out.println("\n===== TEST 4: CHECK STOCK =====");

            System.out.println("Enough stock for 2 Chicken Rice: "
                    + relationshipManager.hasEnoughIngredients(
                            "F001", 2
                    ));

            System.out.println("\n===== TEST 5: USE INGREDIENTS =====");

            relationshipManager.useIngredients("F001", 2);

            System.out.println("Ingredients used successfully!");

            System.out.println("Remaining rice: "
                    + ingredientManager.searchIngredientById(
                            "I001").getQuantity());

            System.out.println("Remaining chicken: "
                    + ingredientManager.searchIngredientById(
                            "I002").getQuantity());

            System.out.println("\n===== TEST 6: INSUFFICIENT STOCK =====");

            relationshipManager.useIngredients("F001", 100);

        } catch (InsufficientStockException |
            InvalidFoodException |
            InvalidIngredientException |
            DuplicateFoodException e) {

            System.out.println("Error: " + e.getMessage());
        }

        try {
            System.out.println("\n===== TEST 7: RESTORE INGREDIENTS =====");

            relationshipManager.restoreIngredients("F001", 2);

            System.out.println("Ingredients restored successfully!");

            System.out.println("Restored rice: "
                    + ingredientManager.searchIngredientById(
                            "I001").getQuantity());

            System.out.println("Restored chicken: "
                    + ingredientManager.searchIngredientById(
                            "I002").getQuantity());

        } catch (InvalidFoodException | InvalidIngredientException e) {
            System.out.println("Error: " + e.getMessage());
        }

        
    
    System.out.println("\n===== TEST 8: DELETE INGREDIENT IN USE =====");

    try {
        relationshipManager.deleteIngredientIfUnused("I001");

        System.out.println("Ingredient deleted successfully!");

    } catch (InvalidIngredientException e) {
        System.out.println("Error: " + e.getMessage());
    }

    System.out.println("\n===== TEST 9: DELETE UNUSED INGREDIENT =====");

    try {
        relationshipManager.deleteIngredientIfUnused("I003");

        System.out.println("Ingredient deleted successfully!");

    } catch (InvalidIngredientException e) {
        System.out.println("Error: " + e.getMessage());
    }
    
    System.out.println("\n===== TEST 10: DELETE FOOD =====");

    try {
        relationshipManager.deleteFoodRelationships("F001");

        System.out.println("Food and its relationships deleted successfully!");

        System.out.println("Remaining foods: "
                + foodManager.getCount());

        System.out.println("Remaining relationships: "
                + relationshipManager.getCount());

    } catch (InvalidFoodException e) {
        System.out.println("Error: " + e.getMessage());
    }

    System.out.println("\n===== FINAL INVENTORY =====");
        ingredientManager.displayAllIngredients();
    }
}
