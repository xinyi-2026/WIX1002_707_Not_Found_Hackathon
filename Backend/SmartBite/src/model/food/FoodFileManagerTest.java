
package model.food;

import java.io.IOException;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;

public class FoodFileManagerTest {

    public static void main(String[] args) {

        try {

            // Step 1: Create original food manager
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
                            false
                    )
            );

            // Step 2: Save foods
            FoodFileManager fileManager =
                    new FoodFileManager("foods.txt");

            System.out.println("===== SAVE FOODS =====");

            fileManager.saveFoods(foodManager);

            // Step 3: Create a new empty manager
            FoodManager newFoodManager = new FoodManager(10);

            // Step 4: Load foods
            System.out.println("\n===== LOAD FOODS =====");

            fileManager.loadFoods(newFoodManager);

            // Step 5: Display loaded foods
            System.out.println("\n===== LOADED FOOD INFORMATION =====");

            newFoodManager.displayAllFoods();

            System.out.println(
                    "\nTotal loaded foods: "
                    + newFoodManager.getCount()
            );

        } catch (IOException |
                 InvalidFoodException |
                 DuplicateFoodException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
