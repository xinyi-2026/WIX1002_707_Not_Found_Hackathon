package model.order;

import model.food.Food;

public class OrderItem {

    private Food food;
    private int quantity;
    private String customization;
    private double addOnPrice;
    private String originalFoodName;
    private double originalFoodPrice;

    public OrderItem(Food food, int quantity,
                 String customization, double addOnPrice) {

        if (food == null) {
            throw new IllegalArgumentException(
                    "Food cannot be null!"
            );
        }
        
        if (food.getName() == null || food.getName().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Food name cannot be empty!"
            );
        }

        if (food.getPrice() < 0
                || Double.isNaN(food.getPrice())
                || Double.isInfinite(food.getPrice())) {

            throw new IllegalArgumentException(
                    "Invalid food price!"
            );
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero!"
            );
        }

        if (customization == null) {
            throw new IllegalArgumentException(
                    "Customization cannot be null!"
            );
        }

        if (addOnPrice < 0
                || Double.isNaN(addOnPrice)
                || Double.isInfinite(addOnPrice)) {

            throw new IllegalArgumentException(
                    "Add-on price cannot be negative or invalid!"
            );
        }

        this.food = new Food(
                food.getFoodId(),
                food.getName(),
                food.getDescription(),
                food.getCategory(),
                food.getPrice(),
                food.isAvailable()
        );
        this.originalFoodName = food.getName();
        this.originalFoodPrice = food.getPrice();
        this.quantity = quantity;
        this.customization = customization.trim();
        this.addOnPrice = addOnPrice;
    }

    public Food getFood() {

        return new Food(
                food.getFoodId(),
                food.getName(),
                food.getDescription(),
                food.getCategory(),
                food.getPrice(),
                food.isAvailable()
        );
    }
    
    public String getOriginalFoodName() {
        return originalFoodName;
    }

    public double getOriginalFoodPrice() {
        return originalFoodPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getCustomization() {
        return customization;
    }

    public double getAddOnPrice() {
        return addOnPrice;
    }

    public void setQuantity(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero!"
            );
        }

        this.quantity = quantity;
    }

    public void setCustomization(String customization) {

        if (customization == null) {
            throw new IllegalArgumentException(
                    "Customization cannot be null!"
            );
        }

        this.customization = customization.trim();
    }

    public void setAddOnPrice(double addOnPrice) {

        if (addOnPrice < 0
                || Double.isNaN(addOnPrice)
                || Double.isInfinite(addOnPrice)) {

            throw new IllegalArgumentException(
                    "Add-on price cannot be negative or invalid!"
            );
        }

        this.addOnPrice = addOnPrice;
    }

    public double getSubtotal() {
        return Math.round(
            (originalFoodPrice + addOnPrice) * quantity * 100.0
        ) / 100.0;
    }

    public void displayOrderItem() {

        System.out.println("Food: " + originalFoodName);
        System.out.println("Quantity: " + quantity);
        System.out.println("Customization: " + customization);
        System.out.println("Add-on Price: RM" + addOnPrice);
        System.out.println("Subtotal: RM" + getSubtotal());
    }
}
