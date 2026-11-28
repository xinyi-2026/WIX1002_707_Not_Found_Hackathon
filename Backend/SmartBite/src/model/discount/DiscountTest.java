package model.discount;

import model.exceptions.InvalidDiscountException;

public class DiscountTest {

    public static void main(String[] args) {

        DiscountManager manager = new DiscountManager(10);

        try {
            System.out.println("===== TEST 1: ADD DISCOUNTS =====");

            manager.addDiscount(new Discount(
                    "D001", "Chicken Rice Discount",
                    "ITEM", 10, "F001", 0, true
            ));

            manager.addDiscount(new Discount(
                    "D002", "Combo Discount",
                    "BUNDLE", 15, null, 10, true
            ));

            manager.addDiscount(new Discount(
                    "D003", "Order Discount",
                    "ORDER", 5, null, 20, true
            ));

            System.out.println("Discounts added: " + manager.getCount());

            System.out.println("\n===== TEST 2: ITEM DISCOUNT =====");

            double itemDiscount =
                    manager.calculateItemDiscount("F001", 20);

            System.out.println("Item discount: RM" + itemDiscount);

            System.out.println("\n===== TEST 3: BUNDLE DISCOUNT =====");

            double bundleDiscount =
                    manager.calculateBundleDiscount(30);

            System.out.println("Bundle discount: RM" + bundleDiscount);

            System.out.println("\n===== TEST 4: ORDER DISCOUNT =====");

            double orderDiscount =
                    manager.calculateOrderDiscount(50);

            System.out.println("Order discount: RM" + orderDiscount);

            System.out.println("\n===== TEST 5: DEACTIVATE DISCOUNT =====");

            manager.deactivateDiscount("D001");

            System.out.println("Item discount after deactivation: RM"
                    + manager.calculateItemDiscount("F001", 20));

            System.out.println("\n===== TEST 6: DISPLAY DISCOUNTS =====");

            manager.displayAllDiscounts();

        } catch (InvalidDiscountException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}