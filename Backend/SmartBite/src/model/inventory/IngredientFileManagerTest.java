
package model.inventory;

import java.io.IOException;
import model.exceptions.InvalidIngredientException;

public class IngredientFileManagerTest {

    public static void main(String[] args) {

        try {

            // Step 1: Create original inventory
            IngredientManager manager =
                    new IngredientManager(10);

            manager.addIngredient(
                    new Ingredient(
                            "I001", "Rice", 20, "kg", 5
                    )
            );

            manager.addIngredient(
                    new Ingredient(
                            "I002", "Chicken", 2, "kg", 5
                    )
            );

            manager.addIngredient(
                    new Ingredient(
                            "I003", "Eggs", 5, "trays", 2
                    )
            );

            // Step 2: Save inventory
            IngredientFileManager fileManager =
                    new IngredientFileManager("ingredients.txt");

            System.out.println("===== SAVE INGREDIENTS =====");

            fileManager.saveIngredients(manager);

            // Step 3: Create a new empty inventory
            IngredientManager newManager =
                    new IngredientManager(10);

            // Step 4: Load inventory
            System.out.println("\n===== LOAD INGREDIENTS =====");

            fileManager.loadIngredients(newManager);

            // Step 5: Display loaded inventory
            System.out.println("\n===== LOADED INVENTORY =====");

            newManager.displayAllIngredients();

            System.out.println(
                    "\nTotal loaded ingredients: " +
                    newManager.getCount()
            );
            
            System.out.println("\n===== TEST 13: DUPLICATE INGREDIENT NAME =====");

            try {
                newManager.addIngredient(
                        new Ingredient("I004", "Rice", 10, "kg", 2)
                );

                System.out.println("Duplicate ingredient was accepted!");

            } catch (InvalidIngredientException e) {
                System.out.println("Validation successful: " + e.getMessage());
            }
            
            System.out.println("\n===== TEST 14: STOCK OVERFLOW =====");

            try {
                newManager.restockIngredient("I001", Double.MAX_VALUE);

                System.out.println("Stock overflow was not detected!");

            } catch (InvalidIngredientException e) {
                System.out.println("Validation successful: " + e.getMessage());
            }

            System.out.println("\n===== TEST 15: DIRECT STOCK OVERFLOW =====");

                try {
                    Ingredient testIngredient = new Ingredient(
                            "I999", "Test Ingredient",
                            20.0, "kg", 5.0
                    );

                    testIngredient.addStock(Double.MAX_VALUE);

                    System.out.println("Stock overflow was not detected!");

                } catch (IllegalArgumentException e) {
                    System.out.println("Validation successful: " + e.getMessage());
                }
                
                System.out.println("\n===== TEST 16: TRIM INGREDIENT INPUT =====");

                Ingredient testIngredient = new Ingredient(
                        " I999 ",
                        " Test Rice ",
                        10.0,
                        " kg ",
                        2.0
                );

                System.out.println("Ingredient ID: [" +
                        testIngredient.getIngredientId() + "]");
                System.out.println("Ingredient Name: [" +
                        testIngredient.getName() + "]");
                System.out.println("Unit: [" +
                        testIngredient.getUnit() + "]");
        } catch (IOException | InvalidIngredientException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
