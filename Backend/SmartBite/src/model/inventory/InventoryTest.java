
package model.inventory;

import model.exceptions.InvalidIngredientException;
import model.exceptions.InsufficientStockException;

public class InventoryTest {

    public static void main(String[] args) {

        IngredientManager manager = new IngredientManager(20);

        try {
            System.out.println("===== TEST 1: ADD INGREDIENT =====");

            Ingredient rice = new Ingredient(
                    "I001", "Rice", 20.0, "kg", 5.0
            );

            Ingredient chicken = new Ingredient(
                    "I002", "Chicken", 0.0, "kg", 3.0
            );

            manager.addIngredient(rice);
            manager.addIngredient(chicken);

            System.out.println("Ingredients added successfully!");
            System.out.println("Total ingredients: " + manager.getCount());

            System.out.println("\n===== TEST 2: SEARCH INGREDIENT =====");

            manager.searchIngredientById("I001")
                    .displayIngredient();

            System.out.println("\n===== TEST 3: CHECK STOCK =====");

            System.out.println("Has enough rice: "
                    + manager.hasEnoughStock("I001", 2.0));

            System.out.println("\n===== TEST 4: USE INGREDIENT =====");

            manager.useIngredient("I001", 3.0);

            System.out.println("Rice used successfully!");
            System.out.println("Remaining rice: "
                    + manager.searchIngredientById("I001").getQuantity());

            System.out.println("\n===== TEST 5: INSUFFICIENT STOCK =====");

            manager.useIngredient("I002", 1.0);

        } catch (InsufficientStockException | InvalidIngredientException e) {
            System.out.println("Error: " + e.getMessage());
        }

        try {
            System.out.println("\n===== TEST 6: RESTOCK INGREDIENT =====");

            manager.restockIngredient("I002", 10.0);

            System.out.println("Chicken restocked successfully!");
            System.out.println("New chicken stock: "
                    + manager.searchIngredientById("I002").getQuantity());

            System.out.println("\n===== TEST 7: UPDATE STOCK =====");

            manager.updateStock("I001", 15.0);

            System.out.println("Rice stock updated: "
                    + manager.searchIngredientById("I001").getQuantity());

            System.out.println("\n===== TEST 8: LOW STOCK =====");

            manager.displayLowStockIngredients();

        } catch (InvalidIngredientException e) {
            System.out.println("Error: " + e.getMessage());
        }

        System.out.println("\n===== FINAL INVENTORY =====");
        manager.displayAllIngredients();
    }
}
