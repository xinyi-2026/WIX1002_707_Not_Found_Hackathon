
package model.food;

import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;

public class FoodManagerTest {

    public static void main(String[] args) {

        FoodManager manager = new FoodManager(20);

        try {
            System.out.println("===== TEST 1: ADD FOOD =====");

            Food food1 = new Food(
                    "F001",
                    "Nasi Lemak",
                    "Traditional Malaysian coconut rice",
                    "Rice",
                    7.50,
                    true
            );

            System.out.println("Food added: "
                    + manager.addFood(food1));

            Food food2 = new Food(
                    "F002",
                    "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice",
                    8.90,
                    true
            );

            System.out.println("Food added: "
                    + manager.addFood(food2));

            System.out.println("Total foods: " + manager.getCount());

            System.out.println("\n===== TEST 2: SEARCH FOOD =====");

            Food result = manager.searchFoodById("F001");

            if (result != null) {
                result.displayFood();
            }

            System.out.println("\n===== TEST 3: UPDATE FOOD =====");

            manager.updateFood(
                    "F001",
                    "Nasi Lemak Special",
                    "Nasi lemak with extra ingredients",
                    "Rice",
                    9.50
            );

            System.out.println("Updated food:");
            manager.searchFoodById("F001").displayFood();

            System.out.println("\n===== TEST 4: UPDATE AVAILABILITY =====");

            manager.updateAvailability("F002", false);

            System.out.println("Chicken Rice available: "
                    + manager.searchFoodById("F002").isAvailable());

            System.out.println("\n===== TEST 5: DUPLICATE FOOD =====");

            Food duplicate = new Food(
                    "F001",
                    "Mee Goreng",
                    "Fried noodles",
                    "Noodles",
                    8.00,
                    true
            );

            manager.addFood(duplicate);

        } catch (InvalidFoodException | DuplicateFoodException e) {
            System.out.println("Error: " + e.getMessage());
        }

        try {
            System.out.println("\n===== TEST 6: DELETE FOOD =====");

            manager.deleteFood("F002");

            System.out.println("Food deleted successfully!");
            System.out.println("Remaining foods: " + manager.getCount());

        } catch (InvalidFoodException e) {
            System.out.println("Error: " + e.getMessage());
        }

        System.out.println("\n===== FINAL FOOD LIST =====");
        manager.displayAllFoods();
    }
}
