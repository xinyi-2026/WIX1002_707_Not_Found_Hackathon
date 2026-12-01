package model.inventory;

import model.food.Food;
import model.food.FoodManager;
import model.order.Cart;
import model.order.OrderItem;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidFoodException;
import model.exceptions.InvalidIngredientException;
import model.exceptions.InsufficientStockException;

public class FoodIngredientManager {

    private FoodIngredient[] foodIngredients;
    private int count;

    private FoodManager foodManager;
    private IngredientManager ingredientManager;

    public FoodIngredientManager(int capacity,
                                 FoodManager foodManager,
                                 IngredientManager ingredientManager) {

        if (capacity <= 0 || foodManager == null ||
            ingredientManager == null) {
            throw new IllegalArgumentException(
                    "Invalid manager configuration!"
            );
        }

        foodIngredients = new FoodIngredient[capacity];
        count = 0;

        this.foodManager = foodManager;
        this.ingredientManager = ingredientManager;
    }

    // Add a food and ingredient relationship
    public boolean addFoodIngredient(FoodIngredient relationship)
            throws InvalidFoodException, InvalidIngredientException{

        if (relationship == null ||
            relationship.getFoodId() == null ||
            relationship.getFoodId().trim().isEmpty()) {

            throw new InvalidFoodException("Invalid food information!");
        }

        if (relationship.getIngredientId() == null ||
            relationship.getIngredientId().trim().isEmpty() ||
            relationship.getQuantityRequired() <= 0 ||
            Double.isNaN(relationship.getQuantityRequired()) ||
            Double.isInfinite(relationship.getQuantityRequired())) {

            throw new InvalidIngredientException(
                    "Invalid ingredient information!"
            );
        }
        String foodId = relationship.getFoodId().trim();
        String ingredientId = relationship.getIngredientId().trim();

        Food food = foodManager.searchFoodById(foodId);

        Ingredient ingredient =
                ingredientManager.searchIngredientById(ingredientId);

        if (food == null) {
            throw new InvalidFoodException("Food not found!");
        }

        if (ingredient == null) {
        throw new InvalidIngredientException("Ingredient not found!");
    }

        if (count >= foodIngredients.length) {
            throw new InvalidIngredientException(
                    "Food ingredient storage is full!"
            );
        }

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(relationship.getFoodId()) &&
                foodIngredients[i].getIngredientId()
                    .equalsIgnoreCase(relationship.getIngredientId())) {

                throw new InvalidIngredientException(
                        "Food ingredient relationship already exists!"
                );
            }
        }

        foodIngredients[count] = relationship;
        count++;

        return true;
    }
    
    public void deleteRelationshipsByFoodId(String foodId)
        throws InvalidFoodException {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException("Invalid food ID!");
        }

        String id = foodId.trim();

        int i = 0;

        while (i < count) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(id)) {

                for (int j = i; j < count - 1; j++) {
                    foodIngredients[j] = foodIngredients[j + 1];
                }

                foodIngredients[count - 1] = null;
                count--;

            } else {
                i++;
            }
        }
    }

    // Calculate required quantity for one food
    public double getRequiredQuantity(String foodId,
                                  String ingredientId) {

        if (foodId == null || foodId.trim().isEmpty()
                || ingredientId == null
                || ingredientId.trim().isEmpty()) {
            return 0;
        }

        String fId = foodId.trim();
        String iId = ingredientId.trim();

        double total = 0;

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(fId)
                    && foodIngredients[i].getIngredientId()
                    .equalsIgnoreCase(iId)) {

                total += foodIngredients[i].getQuantityRequired();
            }
        }

        return total;
    }

    // Check whether all ingredients are sufficient
    public boolean hasEnoughIngredients(String foodId, int foodQuantity)
        throws InvalidFoodException, InvalidIngredientException {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException("Invalid food ID!");
        }

        String id = foodId.trim();

        if (foodManager.searchFoodById(id) == null) {
            throw new InvalidFoodException("Food not found!");
        }

        if (foodQuantity <= 0) {
            throw new InvalidFoodException(
                    "Food quantity must be greater than zero!"
            );
        }
        
        boolean foundRelationship = false;

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(id)) {
                
                foundRelationship = true;

                String ingredientId =
                        foodIngredients[i].getIngredientId();

                double required =
                        getRequiredQuantity(id, ingredientId)
                        * foodQuantity;

                if (!ingredientManager.hasEnoughStock(
                        ingredientId, required)) {
                    return false;
                }
            }
        }

        return foundRelationship;
    }

    // Deduct ingredients for an order
    public boolean useIngredients(String foodId, int foodQuantity)
        throws InvalidFoodException,
               InvalidIngredientException,
               InsufficientStockException {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException("Invalid food ID!");
        }

        String id = foodId.trim();

        if (!hasEnoughIngredients(id, foodQuantity)) {
            throw new InsufficientStockException(
                    "Insufficient ingredient stock!"
            );
        }

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(id)) {

                String ingredientId =
                        foodIngredients[i].getIngredientId();

                double required =
                        getRequiredQuantity(id, ingredientId)
                        * foodQuantity;

                ingredientManager.useIngredient(
                        ingredientId, required
                );
            }
        }

        return true;
    }

    // Restore ingredients when an order is cancelled
    public boolean restoreIngredients(String foodId, int foodQuantity)
        throws InvalidFoodException, InvalidIngredientException {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException("Invalid food ID!");
        }

        String id = foodId.trim();

        if (foodManager.searchFoodById(id) == null) {
            throw new InvalidFoodException("Food not found!");
        }

        if (foodQuantity <= 0) {
            throw new InvalidFoodException(
                    "Food quantity must be greater than zero!"
            );
        }

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(id)) {

                String ingredientId =
                        foodIngredients[i].getIngredientId();

                double required =
                        getRequiredQuantity(id, ingredientId)
                        * foodQuantity;

                ingredientManager.restockIngredient(
                        ingredientId, required
                );
            }
        }

        return true;
    }

    
    // Calculate the combined ingredient usage for every food in a cart.
    private int calculateOrderIngredientUsage(
            Cart cart,
            String[] ingredientIds,
            double[] requiredAmounts)
            throws InvalidFoodException,
                   InvalidIngredientException,
                   InvalidCartException {

        if (cart == null || cart.getCount() <= 0) {
            throw new InvalidCartException("Cart is empty!");
        }

        int usageCount = 0;

        for (int i = 0; i < cart.getCount(); i++) {

            OrderItem item = cart.getItem(i);

            if (item == null || item.getQuantity() <= 0) {
                throw new InvalidCartException(
                        "Invalid cart item!");
            }

            String foodId = item.getFood().getFoodId();

            if (foodManager.searchFoodById(foodId) == null) {
                throw new InvalidFoodException(
                        "Food not found: " + foodId);
            }

            boolean foundRelationship = false;

            for (int j = 0; j < count; j++) {

                FoodIngredient relationship = foodIngredients[j];

                if (!relationship.getFoodId()
                        .equalsIgnoreCase(foodId)) {
                    continue;
                }

                foundRelationship = true;

                String ingredientId =
                        relationship.getIngredientId();

                double required =
                        relationship.getQuantityRequired()
                        * item.getQuantity();

                int existingIndex = -1;

                // Find whether another food already uses this ingredient.
                for (int k = 0; k < usageCount; k++) {

                    if (ingredientIds[k]
                            .equalsIgnoreCase(ingredientId)) {

                        existingIndex = k;
                        break;
                    }
                }

                if (existingIndex >= 0) {

                    requiredAmounts[existingIndex] += required;

                } else {

                    if (usageCount >= ingredientIds.length) {
                        throw new InvalidIngredientException(
                                "Ingredient usage capacity exceeded!");
                    }

                    ingredientIds[usageCount] = ingredientId;
                    requiredAmounts[usageCount] = required;
                    usageCount++;
                }
            }

            if (!foundRelationship) {
                throw new InvalidFoodException(
                        "No ingredient relationships found for "
                        + foodId);
            }
        }

        return usageCount;
    }

    // Check the combined stock requirement for the entire cart.
    public boolean checkOrderAvailability(Cart cart)
            throws InvalidFoodException,
                   InvalidIngredientException,
                   InvalidCartException {

        String[] ingredientIds =
                new String[ingredientManager.getCount()];

        double[] requiredAmounts =
                new double[ingredientManager.getCount()];

        int usageCount = calculateOrderIngredientUsage(
                cart, ingredientIds, requiredAmounts);

        for (int i = 0; i < usageCount; i++) {

            if (!ingredientManager.hasEnoughStock(
                    ingredientIds[i], requiredAmounts[i])) {

                return false;
            }
        }

        return true;
    }

    // Deduct ingredients only after checking the entire cart.
    public boolean useIngredientsForOrder(Cart cart)
            throws InvalidFoodException,
                   InvalidIngredientException,
                   InsufficientStockException,
                   InvalidCartException {

        synchronized (ingredientManager) {

            String[] ingredientIds =
                    new String[ingredientManager.getCount()];

            double[] requiredAmounts =
                    new double[ingredientManager.getCount()];

            int usageCount = calculateOrderIngredientUsage(
                    cart, ingredientIds, requiredAmounts);

            // Validate every ingredient before deducting any stock.
            for (int i = 0; i < usageCount; i++) {

                if (!ingredientManager.hasEnoughStock(
                        ingredientIds[i], requiredAmounts[i])) {

                    throw new InsufficientStockException(
                            "Insufficient combined stock for ingredient "
                            + ingredientIds[i]);
                }
            }

            // All ingredients are sufficient. Deduct them now.
            for (int i = 0; i < usageCount; i++) {

                ingredientManager.useIngredient(
                        ingredientIds[i],
                        requiredAmounts[i]);
            }
        }

        return true;
    }

    
    // Delete all ingredient relationships belonging to a food
    public boolean deleteFoodRelationships(String foodId)
        throws InvalidFoodException {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new InvalidFoodException("Invalid food ID!");
        }

        String id = foodId.trim();

        if (foodManager.searchFoodById(id) == null) {
            throw new InvalidFoodException("Food not found!");
        }

        int i = 0;

        while (i < count) {

            if (foodIngredients[i].getFoodId()
                    .equalsIgnoreCase(id)) {

                for (int j = i; j < count - 1; j++) {
                    foodIngredients[j] = foodIngredients[j + 1];
                }

                foodIngredients[count - 1] = null;
                count--;

            } else {
                i++;
            }
        }

        return foodManager.deleteFood(id);
    }

    public int getCount() {
        return count;
    }
    
    // Check whether an ingredient is used by any food
    public boolean isIngredientUsed(String ingredientId) {

        if (ingredientId == null || ingredientId.trim().isEmpty()) {
            return false;
        }

        String id = ingredientId.trim();

        for (int i = 0; i < count; i++) {

            if (foodIngredients[i].getIngredientId()
                    .equalsIgnoreCase(id)) {

                return true;
            }
        }

        return false;
    }
    // Delete ingredient only if it is not used by any food
    public boolean deleteIngredientIfUnused(String ingredientId)
            throws InvalidIngredientException {

        if (ingredientId == null || ingredientId.trim().isEmpty()) {
            throw new InvalidIngredientException(
                    "Invalid ingredient ID!"
            );
        }

        String id = ingredientId.trim();

        if (isIngredientUsed(id)) {
            throw new InvalidIngredientException(
                    "Cannot delete ingredient because it is used by food!"
            );
        }

        return ingredientManager.deleteIngredient(id);
    }

    // Get relationship by index
    public FoodIngredient getFoodIngredient(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return foodIngredients[index];
    }

    public void displayAllRelationships() {

        for (int i = 0; i < count; i++) {
            System.out.println("-------------------------");
            foodIngredients[i].displayFoodIngredient();
        }
    }
}
