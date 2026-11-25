package model.inventory;

public class FoodIngredient {

    private String foodId;
    private String ingredientId;
    private double quantityRequired;

    public FoodIngredient(String foodId, String ingredientId,double quantityRequired) {

        if (foodId == null || foodId.trim().isEmpty()) {
            throw new IllegalArgumentException("Food ID cannot be empty!");
        }

        if (ingredientId == null || ingredientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ingredient ID cannot be empty!");
        }

        if (quantityRequired <= 0 ||
            Double.isNaN(quantityRequired) ||
            Double.isInfinite(quantityRequired)) {

            throw new IllegalArgumentException(
                    "Quantity required must be greater than zero!"
            );
        }

    this.foodId = foodId.trim();
    this.ingredientId = ingredientId.trim();
    this.quantityRequired = quantityRequired;
}

    public String getFoodId() {
        return foodId;
    }

    public String getIngredientId() {
        return ingredientId;
    }

    public double getQuantityRequired() {
        return quantityRequired;
    }

    public void setQuantityRequired(double quantityRequired) {

        if (quantityRequired <= 0 ||
                Double.isNaN(quantityRequired) ||
                Double.isInfinite(quantityRequired)) {

            throw new IllegalArgumentException(
                    "Quantity required must be greater than zero!"
            );
        }

        this.quantityRequired = quantityRequired;
    }

    public void displayFoodIngredient() {

        System.out.println("Food ID: " + foodId);
        System.out.println("Ingredient ID: " + ingredientId);
        System.out.println("Quantity Required: "
                + quantityRequired);
    }
}
