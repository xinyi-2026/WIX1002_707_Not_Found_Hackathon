
package model.discount;

public class DiscountFileManagerTest {

    public static void main(String[] args) {

        DiscountManager manager1 = new DiscountManager(10);

        try {
            manager1.addDiscount(
                new Discount(
                    "D001", "Chicken Rice Discount",
                    "ITEM", 10, "F001", 0, true
                )
            );

            manager1.addDiscount(
                new Discount(
                    "D002", "Lunch Bundle",
                    "BUNDLE", 15, null, 20, true
                )
            );

            manager1.addDiscount(
                new Discount(
                    "D003", "Special Promotion",
                    "ORDER", 5, null, 30, false
                )
            );

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }

        DiscountFileManager fileManager =
                new DiscountFileManager("discounts.txt");

        System.out.println("===== SAVE DISCOUNTS =====");
        fileManager.saveDiscounts(manager1);

        DiscountManager manager2 = new DiscountManager(10);

        System.out.println("\n===== LOAD DISCOUNTS =====");
        fileManager.loadDiscounts(manager2);

        System.out.println("\n===== LOADED DISCOUNTS =====");
        manager2.displayAllDiscounts();

        System.out.println("\n===== TEST DISCOUNT =====");

        Discount discount = manager2.getDiscount("D001");

        if (discount != null) {
            System.out.println(
                    "Discount ID: " + discount.getDiscountId()
            );

            System.out.println(
                    "Discount Active: " + discount.isActive()
            );

            System.out.println(
                    "Discount on RM20: RM"
                    + discount.calculateDiscount(20)
            );
        }
    }
}
