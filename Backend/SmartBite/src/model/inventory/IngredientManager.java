package model.inventory;

import java.math.BigDecimal;
import model.exceptions.InvalidIngredientException;
import model.exceptions.InsufficientStockException;

public class IngredientManager {

    private Ingredient[] ingredients;
    private int count;

    public IngredientManager(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!"
            );
        }

        ingredients = new Ingredient[capacity];
        count = 0;
    }

    // Add ingredient
    public boolean addIngredient(Ingredient ingredient)
            throws InvalidIngredientException {

        if (ingredient == null) {
            throw new InvalidIngredientException(
                    "Ingredient cannot be null!"
            );
        }

        if (ingredient.getIngredientId() == null ||
            ingredient.getIngredientId().trim().isEmpty() ||
            ingredient.getName() == null ||
            ingredient.getName().trim().isEmpty() ||
            ingredient.getUnit() == null ||
            ingredient.getUnit().trim().isEmpty()) {

            throw new InvalidIngredientException(
                    "Ingredient information is incomplete!"
            );
        }

        if (ingredient.getQuantity() < 0 ||
            ingredient.getReorderLevel() < 0 ||
            Double.isNaN(ingredient.getQuantity()) ||
            Double.isNaN(ingredient.getReorderLevel()) ||
            Double.isInfinite(ingredient.getQuantity()) ||
            Double.isInfinite(ingredient.getReorderLevel())) {

            throw new InvalidIngredientException(
                    "Invalid ingredient quantity!"
            );
        }

        if (count >= ingredients.length) {
            throw new InvalidIngredientException(
                    "Ingredient storage is full!"
            );
        }

        if (searchIngredientById(ingredient.getIngredientId()) != null) {
            throw new InvalidIngredientException(
                    "Ingredient ID already exists!"
            );
        }
        
        if (searchIngredientByName(ingredient.getName()) != null) {
            throw new InvalidIngredientException(
                    "Ingredient name already exists!"
            );
        }

        ingredients[count] = ingredient;
        count++;

        return true;
    }

    // Search ingredient by ID
    public Ingredient searchIngredientById(String ingredientId) {

        if (ingredientId == null || ingredientId.trim().isEmpty()) {
            return null;
        }

        String searchId = ingredientId.trim();

        for (int i = 0; i < count; i++) {

            if (ingredients[i].getIngredientId()
                    .equalsIgnoreCase(searchId)) {

                return ingredients[i];
            }
        }

        return null;
    }

    // Search ingredient by name
    public Ingredient searchIngredientByName(String name) {

        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        String searchName = name.trim();

        for (int i = 0; i < count; i++) {

            if (ingredients[i].getName()
                    .equalsIgnoreCase(searchName)) {

                return ingredients[i];
            }
        }

        return null;
    }

    // Update stock quantity directly
    public boolean updateStock(String ingredientId, double quantity)
            throws InvalidIngredientException {

        Ingredient ingredient = searchIngredientById(ingredientId);

        if (ingredient == null) {
            throw new InvalidIngredientException(
                    "Ingredient not found!"
            );
        }

        if (quantity < 0 ||
            Double.isNaN(quantity) ||
            Double.isInfinite(quantity)) {

            throw new InvalidIngredientException(
                    "Stock quantity cannot be negative or invalid!"
            );
        }

        ingredient.setQuantity(quantity);

        return true;
    }

    // Restock ingredient
    public boolean restockIngredient(String ingredientId, double amount)
            throws InvalidIngredientException {

        Ingredient ingredient = searchIngredientById(ingredientId);

        if (ingredient == null) {
            throw new InvalidIngredientException(
                    "Ingredient not found!"
            );
        }

        if (amount <= 0 ||
            Double.isNaN(amount) ||
            Double.isInfinite(amount)) {

            throw new InvalidIngredientException(
                    "Restock amount must be greater than zero!"
            );
        }

        BigDecimal newQuantity = BigDecimal.valueOf(ingredient.getQuantity())
        .add(BigDecimal.valueOf(amount));

        if (newQuantity.compareTo(BigDecimal.valueOf(Double.MAX_VALUE)) > 0) {
            throw new InvalidIngredientException(
                    "Stock quantity is too large!"
            );
        }

        ingredient.addStock(amount);

        return true;
    }

    // Use ingredient
    public boolean useIngredient(String ingredientId, double amount)
            throws InvalidIngredientException, InsufficientStockException {

        Ingredient ingredient = searchIngredientById(ingredientId);

        if (ingredient == null) {
            throw new InvalidIngredientException(
                    "Ingredient not found!"
            );
        }

        if (amount <= 0 ||
            Double.isNaN(amount) ||
            Double.isInfinite(amount)) {

            throw new InvalidIngredientException(
                    "Usage amount must be greater than zero!"
            );
        }

        if (ingredient.getQuantity() < amount) {
            throw new InsufficientStockException(
                    "Insufficient ingredient stock!"
            );
        }

        ingredient.setQuantity(
                ingredient.getQuantity() - amount
        );

        return true;
    }

    // Check whether enough stock is available
    public boolean hasEnoughStock(String ingredientId, double amount)
            throws InvalidIngredientException {

        Ingredient ingredient = searchIngredientById(ingredientId);

        if (ingredient == null) {
            throw new InvalidIngredientException(
                    "Ingredient not found!"
            );
        }

        if (amount < 0 ||
            Double.isNaN(amount) ||
            Double.isInfinite(amount)) {

            throw new InvalidIngredientException(
                    "Invalid required quantity!"
            );
        }

        return ingredient.getQuantity() >= amount;
    }

    // Check low stock
    public void displayLowStockIngredients() {

        System.out.println("===== LOW STOCK INGREDIENTS =====");

        boolean found = false;

        for (int i = 0; i < count; i++) {

            if (ingredients[i].isLowStock()) {
                ingredients[i].displayIngredient();
                found = true;
            }
        }

        if (!found) {
            System.out.println("No low stock ingredients!");
        }
    }
    
    // Delete ingredient by ID
    public boolean deleteIngredient(String ingredientId)
            throws InvalidIngredientException {

        if (ingredientId == null ||
            ingredientId.trim().isEmpty()) {

            throw new InvalidIngredientException(
                    "Invalid ingredient ID!"
            );
        }

        int index = -1;

        for (int i = 0; i < count; i++) {

            if (ingredients[i].getIngredientId()
        .equalsIgnoreCase(ingredientId.trim())) {

                index = i;
                break;
            }
        }

        if (index == -1) {
            throw new InvalidIngredientException(
                    "Ingredient not found!"
            );
        }

        for (int i = index; i < count - 1; i++) {
            ingredients[i] = ingredients[i + 1];
        }

        ingredients[count - 1] = null;
        count--;

        return true;
    }

    public int getCount() {
        return count;
    }

    public Ingredient getIngredient(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return ingredients[index];
    }

    // Display all ingredients
    public void displayAllIngredients() {

        for (int i = 0; i < count; i++) {
            System.out.println("-------------------------");
            ingredients[i].displayIngredient();
        }
    }
}
