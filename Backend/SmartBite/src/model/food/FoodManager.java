package model.food;

import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;

public class FoodManager {

    private Food[] foods;
    private int count;

    public FoodManager(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!"
            );
        }

        foods = new Food[capacity];
        count = 0;
    }

    // Add food
    public boolean addFood(Food food)
            throws InvalidFoodException, DuplicateFoodException {

        if (food == null) {
            throw new InvalidFoodException("Food cannot be null!");
        }

        if (food.getFoodId() == null ||
            food.getFoodId().trim().isEmpty() ||
            food.getName() == null ||
            food.getName().trim().isEmpty() ||
            food.getCategory() == null ||
            food.getCategory().trim().isEmpty()) {

            throw new InvalidFoodException(
                    "Food ID, name and category are required!"
            );
        }

        if (food.getPrice() <= 0 ||
            Double.isNaN(food.getPrice()) ||
            Double.isInfinite(food.getPrice())) {

            throw new InvalidFoodException(
                    "Food price must be greater than zero!"
            );
        }

        if (count >= foods.length) {
            throw new InvalidFoodException("Food storage is full!");
        }

        if (searchFoodById(food.getFoodId()) != null) {
            throw new DuplicateFoodException(
                    "Food ID already exists!"
            );
        }

        foods[count] = food;
        count++;

        return true;
    }

    // Search food by ID
    public Food searchFoodById(String foodId) {

        if (foodId == null) {
            return null;
        }

        for (int i = 0; i < count; i++) {
            if (foods[i].getFoodId().equalsIgnoreCase(foodId)) {
                return foods[i];
            }
        }

        return null;
    }

    // Search food by name
    public Food searchFoodByName(String name) {

        if (name == null) {
            return null;
        }

        for (int i = 0; i < count; i++) {
            if (foods[i].getName().equalsIgnoreCase(name)) {
                return foods[i];
            }
        }

        return null;
    }

    // Update food
    public boolean updateFood(String foodId, String name,
                              String description, String category,
                              double price)
            throws InvalidFoodException {

        Food food = searchFoodById(foodId);

        if (food == null) {
            throw new InvalidFoodException("Food not found!");
        }

        if (name == null || name.trim().isEmpty() ||
            category == null || category.trim().isEmpty() ||
            price <= 0 || Double.isNaN(price) ||
            Double.isInfinite(price)) {

            throw new InvalidFoodException(
                    "Invalid food information!"
            );
        }

        food.setName(name);
        food.setDescription(description);
        food.setCategory(category);
        food.setPrice(price);

        return true;
    }

    // Delete food
    public boolean deleteFood(String foodId)
            throws InvalidFoodException {

        int index = -1;

        for (int i = 0; i < count; i++) {
            if (foods[i].getFoodId().equalsIgnoreCase(foodId)) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            throw new InvalidFoodException("Food not found!");
        }

        for (int i = index; i < count - 1; i++) {
            foods[i] = foods[i + 1];
        }

        foods[count - 1] = null;
        count--;

        return true;
    }

    // Update availability
    public boolean updateAvailability(String foodId, boolean available)
            throws InvalidFoodException {

        Food food = searchFoodById(foodId);

        if (food == null) {
            throw new InvalidFoodException("Food not found!");
        }

        food.setManualAvailable(available);

        return true;
    }

    // Get food by position
    public Food getFood(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return foods[index];
    }

    // Get total food count
    public int getCount() {
        return count;
    }

    // Display all foods
    public void displayAllFoods() {

        for (int i = 0; i < count; i++) {
            System.out.println("-------------------------");
            foods[i].displayFood();
        }
    }
}
