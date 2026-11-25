
package model.inventory;

import java.math.BigDecimal;

public class Ingredient {

    private String ingredientId;
    private String name;
    private double quantity;
    private String unit;
    private double reorderLevel;

    public Ingredient(String ingredientId, String name, double quantity, String unit, double reorderLevel) {

      if (ingredientId == null || ingredientId.trim().isEmpty()) {
          throw new IllegalArgumentException("Ingredient ID cannot be empty!");
      }

      if (name == null || name.trim().isEmpty()) {
          throw new IllegalArgumentException("Ingredient name cannot be empty!");
      }

      if (unit == null || unit.trim().isEmpty()) {
          throw new IllegalArgumentException("Ingredient unit cannot be empty!");
      }

      if (quantity < 0 || Double.isNaN(quantity)
              || Double.isInfinite(quantity)) {
          throw new IllegalArgumentException("Invalid ingredient quantity!");
      }

      if (reorderLevel < 0 || Double.isNaN(reorderLevel)
              || Double.isInfinite(reorderLevel)) {
          throw new IllegalArgumentException("Invalid reorder level!");
      }

      this.ingredientId = ingredientId.trim();
      this.name = name.trim();
      this.quantity = quantity;
      this.unit = unit.trim();
      this.reorderLevel = reorderLevel;
  }

    public String getIngredientId() {
        return ingredientId;
    }

    public String getName() {
        return name;
    }

    public double getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public double getReorderLevel() {
        return reorderLevel;
    }

    public void setQuantity(double quantity) {

        if (quantity < 0 || Double.isNaN(quantity)
                || Double.isInfinite(quantity)) {

            throw new IllegalArgumentException(
                    "Invalid ingredient quantity!"
            );
        }

        this.quantity = quantity;
    }

    public void setReorderLevel(double reorderLevel) {

        if (reorderLevel < 0 || Double.isNaN(reorderLevel)
                || Double.isInfinite(reorderLevel)) {

            throw new IllegalArgumentException(
                    "Invalid reorder level!"
            );
        }

        this.reorderLevel = reorderLevel;
    }

    public void addStock(double amount) {

        if (amount <= 0 || Double.isNaN(amount)
                || Double.isInfinite(amount)) {

            throw new IllegalArgumentException(
                    "Stock amount must be greater than zero!"
            );
        }

        BigDecimal newQuantity = BigDecimal.valueOf(quantity)
                .add(BigDecimal.valueOf(amount));

        if (newQuantity.compareTo(
                BigDecimal.valueOf(Double.MAX_VALUE)) > 0) {

            throw new IllegalArgumentException(
                    "Stock quantity is too large!"
            );
        }

        quantity = newQuantity.doubleValue();
    }

    public boolean isLowStock() {
        return quantity <= reorderLevel;
    }

    public void displayIngredient() {
        System.out.println("Ingredient ID: " + ingredientId);
        System.out.println("Name: " + name);
        System.out.println("Quantity: " + quantity + " " + unit);
        System.out.println("Reorder Level: " + reorderLevel);
        System.out.println("Low Stock: " + isLowStock());
    }
}
