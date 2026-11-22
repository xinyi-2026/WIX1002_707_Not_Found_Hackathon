/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class CartTest {
    public static void main(String[] args) {

        // Create Food objects
        Food chickenRice = new Food("F001", "Chicken Rice", 8.00, true);
        Food friedRice = new Food("F002", "Fried Rice", 6.50, true);
        Food milo = new Food("F003", "Milo", 3.00, true);

        // Create OrderItem objects
        OrderItem item1 = new OrderItem(chickenRice, 2);
        OrderItem item2 = new OrderItem(friedRice, 1);
        OrderItem item3 = new OrderItem(milo, 2);

        // Create Cart
        Cart cart = new Cart(5);

        // Add items
        System.out.println("Add item 1: " + cart.addItem(item1));
        System.out.println("Add item 2: " + cart.addItem(item2));
        System.out.println("Add item 3: " + cart.addItem(item3));

        // Display total
        System.out.println("\n===== CART DETAILS =====");
        System.out.println("Total: RM" + cart.calculateTotal());

        // Remove item at index 1
        System.out.println("\nRemove item at index 1: " + cart.removeItem(1));

        // Display total after removing
        System.out.println("Total after removal: RM" + cart.calculateTotal());
    }
}
