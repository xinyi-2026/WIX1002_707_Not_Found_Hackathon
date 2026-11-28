package model.order;

import model.food.Food;
import model.exceptions.InvalidCartException;

public class Cart {

    private OrderItem[] items;
    private int count;

    public Cart(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Cart capacity must be greater than zero!"
            );
        }

        items = new OrderItem[capacity];
        count = 0;
    }

    // Add food to cart
    public boolean addItem(Food food, int quantity,
                           String customization, double addOnPrice)
            throws InvalidCartException{

        if (food == null) {
            throw new InvalidCartException("Food cannot be null!");
        }

        if (!food.isAvailable()) {
            throw new InvalidCartException("Food is unavailable!");
        }

        if (quantity <= 0) {
            throw new InvalidCartException(
                    "Quantity must be greater than zero!"
            );
        }

        if (addOnPrice < 0 ||
            Double.isNaN(addOnPrice) ||
            Double.isInfinite(addOnPrice)) {

            throw new InvalidCartException("Invalid add-on price!");
        }

        if (count >= items.length) {
            throw new InvalidCartException("Cart is full!");
        }

        items[count] = new OrderItem(
                food, quantity, customization, addOnPrice
        );

        count++;

        return true;
    }

    // Update quantity
    public boolean updateQuantity(int index, int quantity)
            throws InvalidCartException{

        if (index < 0 || index >= count) {
            throw new InvalidCartException("Cart item not found!");
        }

        if (quantity <= 0) {
            throw new InvalidCartException(
                    "Quantity must be greater than zero!"
            );
        }

        items[index].setQuantity(quantity);

        return true;
    }

    // Remove item
    public boolean removeItem(int index)
            throws InvalidCartException{

        if (index < 0 || index >= count) {
            throw new InvalidCartException("Cart item not found!");
        }

        for (int i = index; i < count - 1; i++) {
            items[i] = items[i + 1];
        }

        items[count - 1] = null;
        count--;

        return true;
    }

    // Calculate cart total
    public double getTotal() {

        double total = 0;

        for (int i = 0; i < count; i++) {
            total += items[i].getSubtotal();
        }

        return Math.round(total * 100.0) / 100.0;
    }
    public int getCount() {
        return count;
    }

    public OrderItem getItem(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return new OrderItem(
                items[index].getFood(),
                items[index].getQuantity(),
                items[index].getCustomization(),
                items[index].getAddOnPrice()
        );
    }

    public void displayCart() {

        System.out.println("===== SHOPPING CART =====");

        for (int i = 0; i < count; i++) {
            System.out.println("-------------------------");
            items[i].displayOrderItem();
        }

        System.out.println("-------------------------");
        System.out.println("Cart Total: RM" + getTotal());
    }

    public void clearCart() {

        for (int i = 0; i < count; i++) {
            items[i] = null;
        }

        count = 0;
    }
}
