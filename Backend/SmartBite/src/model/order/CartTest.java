package model.order;

import model.food.Food;
import model.exceptions.InvalidCartException;

public class CartTest {

    public static void main(String[] args) {

        Cart cart = new Cart(10);

        try {
            System.out.println("===== TEST 1: ADD FOOD =====");

            Food chickenRice = new Food(
                    "F001",
                    "Chicken Rice",
                    "Steamed chicken with rice",
                    "Rice",
                    8.90,
                    true
            );

            cart.addItem(chickenRice, 2, "Extra rice, Add egg", 2.50);

            System.out.println("Food added successfully!");
            System.out.println("Cart items: " + cart.getCount());

            System.out.println("\n===== TEST 2: DISPLAY CART =====");

            cart.displayCart();

            System.out.println("\n===== TEST 3: UPDATE QUANTITY =====");

            cart.updateQuantity(0, 3);

            System.out.println("New quantity: "
                    + cart.getItem(0).getQuantity());

            System.out.println("New subtotal: RM"
                    + cart.getItem(0).getSubtotal());

            System.out.println("\n===== TEST 4: UPDATE CUSTOMIZATION =====");

            cart.getItem(0).setCustomization("Regular rice");
            cart.getItem(0).setAddOnPrice(0.0);

            System.out.println("Customization updated: "
                    + cart.getItem(0).getCustomization());

            System.out.println("New subtotal: RM"
                    + cart.getItem(0).getSubtotal());

            System.out.println("\n===== TEST 5: REMOVE ITEM =====");

            cart.removeItem(0);

            System.out.println("Item removed successfully!");
            System.out.println("Remaining items: " + cart.getCount());

            System.out.println("\n===== TEST 6: CART TOTAL =====");

            System.out.println("Cart total: RM" + cart.getTotal());

        } catch (InvalidCartException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
