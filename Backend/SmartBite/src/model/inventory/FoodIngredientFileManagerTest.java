
package model.inventory;

import java.io.IOException;
import model.food.Food;
import model.food.FoodManager;
import model.exceptions.DuplicateFoodException;
import model.exceptions.InvalidIngredientException;
import model.exceptions.InvalidFoodException;

public class FoodIngredientFileManagerTest {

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

            // Step 2: Create ingredient manager
            IngredientManager ingredientManager =
                    new IngredientManager(10);

            ingredientManager.addIngredient(
                    new Ingredient(
                            "I001", "Rice", 20, "kg", 5
                    )
            );

            ingredientManager.addIngredient(
                    new Ingredient(
                            "I002", "Chicken", 10, "kg", 3
                    )
            );

            // Step 3: Create relationship manager
            FoodIngredientManager manager =
                    new FoodIngredientManager(
                            10,
                            foodManager,
                            ingredientManager
                    );

            manager.addFoodIngredient(
                    new FoodIngredient("F001", "I001", 0.2)
            );

            manager.addFoodIngredient(
                    new FoodIngredient("F001", "I002", 0.15)
            );

            // Step 4: Save relationships
            FoodIngredientFileManager fileManager =
                    new FoodIngredientFileManager(
                            "food_ingredients.txt"
                    );

            System.out.println(
                    "===== SAVE RELATIONSHIPS ====="
            );

            fileManager.saveRelationships(manager);

            // Step 5: Create a new empty relationship manager
            FoodIngredientManager newManager =
                    new FoodIngredientManager(
                            10,
                            foodManager,
                            ingredientManager
                    );

            // Step 6: Load relationships
            System.out.println(
                    "\n===== LOAD RELATIONSHIPS ====="
            );

            fileManager.loadRelationships(newManager);

            // Step 7: Display loaded relationships
            System.out.println(
                    "\n===== LOADED RELATIONSHIPS ====="
            );

            newManager.displayAllRelationships();

            System.out.println(
                    "\nTotal loaded relationships: " +
                    newManager.getCount()
            );

        } catch (IOException |
            InvalidFoodException |
            InvalidIngredientException |
            DuplicateFoodException e) {

            System.out.println("Error: " + e.getMessage());
        }
        
        System.out.println("\n===== TEST 11: INVALID FOOD INGREDIENT =====");

        try {
            new FoodIngredient("F001", "I001", -1);

            System.out.println("Invalid relationship was accepted!");

        } catch (IllegalArgumentException e) {
            System.out.println("Validation successful: " + e.getMessage());
        }
        
        System.out.println("\n===== TEST 12: INVALID INGREDIENT =====");

        try {
            new Ingredient("I004", "Salt", -5.0, "kg", 1.0);

            System.out.println("Invalid ingredient was accepted!");

        } catch (IllegalArgumentException e) {
            System.out.println("Validation successful: " + e.getMessage());
        }
    }
}
