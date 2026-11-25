package model.order;

import model.food.Food;

public class OrderItem {

    private Food food;
    private int quantity;
    private String customization;
    private double addOnPrice;

    public OrderItem(Food food, int quantity,
                     String customization, double addOnPrice) {

        this.food = food;
        this.quantity = quantity;
        this.customization = customization;
        this.addOnPrice = addOnPrice;
    }

    public Food getFood() {
        return food;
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
        this.quantity = quantity;
    }

    public void setCustomization(String customization) {
        this.customization = customization;
    }

    public void setAddOnPrice(double addOnPrice) {
        this.addOnPrice = addOnPrice;
    }

    public double getSubtotal() {
        return (food.getPrice() + addOnPrice) * quantity;
    }

    public void displayOrderItem() {

        System.out.println("Food: " + food.getName());
        System.out.println("Quantity: " + quantity);
        System.out.println("Customization: " + customization);
        System.out.println("Add-on Price: RM" + addOnPrice);
        System.out.println("Subtotal: RM" + getSubtotal());
    }
}
