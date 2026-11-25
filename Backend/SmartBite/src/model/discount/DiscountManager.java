package model.discount;

import model.exceptions.InvalidFoodException;

public class DiscountManager {

    private Discount[] discounts;
    private int count;

    public DiscountManager(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!");
        }

        discounts = new Discount[capacity];
        count = 0;
    }

    public boolean addDiscount(Discount discount)
            throws InvalidFoodException {

        if (discount == null) {
            throw new InvalidFoodException("Discount cannot be null!");
        }

        if (discount.getDiscountId() == null
                || discount.getDiscountId().trim().isEmpty()) {
            throw new InvalidFoodException("Invalid discount ID!");
        }

        if (discount.getDiscountValue() <= 0
                || discount.getDiscountValue() > 100) {
            throw new InvalidFoodException("Invalid discount percentage!");
        }

        if (discount.getMinimumSpend() < 0) {
            throw new InvalidFoodException("Invalid minimum spend!");
        }

        if (count >= discounts.length) {
            throw new InvalidFoodException("Discount list is full!");
        }

        for (int i = 0; i < count; i++) {
            if (discounts[i].getDiscountId().equals(
                    discount.getDiscountId())) {
                throw new InvalidFoodException(
                        "Discount ID already exists!");
            }
        }

        String type = discount.getType();

        if (type == null
                || !(type.equalsIgnoreCase("ITEM")
                || type.equalsIgnoreCase("BUNDLE")
                || type.equalsIgnoreCase("ORDER"))) {
            throw new InvalidFoodException("Invalid discount type!");
        }

        discounts[count] = discount;
        count++;

        return true;
    }

    public Discount getDiscount(String discountId) {

        for (int i = 0; i < count; i++) {
            if (discounts[i].getDiscountId().equals(discountId)) {
                return discounts[i];
            }
        }

        return null;
    }

    public boolean deactivateDiscount(String discountId)
            throws InvalidFoodException {

        Discount discount = getDiscount(discountId);

        if (discount == null) {
            throw new InvalidFoodException("Discount not found!");
        }

        discount.setActive(false);
        return true;
    }

    public double calculateItemDiscount(String foodId, double subtotal) {

        double totalDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && discount.getType().equalsIgnoreCase("ITEM")
                    && foodId.equals(discount.getFoodId())) {

                totalDiscount += discount.calculateDiscount(subtotal);
            }
        }

        return Math.min(totalDiscount, subtotal);
    }

    public double calculateBundleDiscount(double bundleAmount) {

        double totalDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && discount.getType().equalsIgnoreCase("BUNDLE")) {

                totalDiscount += discount.calculateDiscount(bundleAmount);
            }
        }

        return Math.min(totalDiscount, bundleAmount);
    }

    public double calculateOrderDiscount(double orderTotal) {

        double totalDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && discount.getType().equalsIgnoreCase("ORDER")) {

                totalDiscount += discount.calculateDiscount(orderTotal);
            }
        }

        return Math.min(totalDiscount, orderTotal);
    }

    public int getCount() {
        return count;
    }

    public Discount getDiscountByIndex(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return discounts[index];
    }
    
    public void displayAllDiscounts() {

        System.out.println("===== DISCOUNT LIST =====");

        for (int i = 0; i < count; i++) {
            discounts[i].displayDiscount();
            System.out.println("-------------------------");
        }
    }
}