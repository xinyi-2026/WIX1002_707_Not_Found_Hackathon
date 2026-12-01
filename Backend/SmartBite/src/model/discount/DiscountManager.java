package model.discount;

import model.exceptions.InvalidDiscountException;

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
        throws InvalidDiscountException {

        if (discount == null) {
            throw new InvalidDiscountException("Discount cannot be null!");
        }

        if (discount.getDiscountId() == null
                || discount.getDiscountId().trim().isEmpty()) {
            throw new InvalidDiscountException("Invalid discount ID!");
        }

        String discountType = discount.getType();

        boolean isFixedAmount =
                "FIXED".equalsIgnoreCase(discountType);

        if (discount.getDiscountValue() < 0
                || Double.isNaN(discount.getDiscountValue())
                || Double.isInfinite(discount.getDiscountValue())
                || (!isFixedAmount && discount.getDiscountValue() > 100)
                || (!"BUNDLE".equalsIgnoreCase(discountType)
                    && discount.getDiscountValue() == 0)) {

            throw new InvalidDiscountException(
                    "Invalid discount value!");
        }

        if (discount.getMinimumSpend() < 0
                || Double.isNaN(discount.getMinimumSpend())
                || Double.isInfinite(discount.getMinimumSpend())) {

            throw new InvalidDiscountException("Invalid minimum spend!");
        }

        if (count >= discounts.length) {
            throw new InvalidDiscountException("Discount list is full!");
        }

        for (int i = 0; i < count; i++) {
            if (discounts[i].getDiscountId().equalsIgnoreCase(
                    discount.getDiscountId().trim())) {

                throw new InvalidDiscountException(
                        "Discount ID already exists!");
            }
        }

        String type = discount.getType();

        if (type == null
                || !(type.equalsIgnoreCase("ITEM")
                || type.equalsIgnoreCase("BUNDLE")
                || type.equalsIgnoreCase("ORDER")
                || type.equalsIgnoreCase("FIXED"))) {

            throw new InvalidDiscountException("Invalid discount type!");
        }

        discounts[count] = discount;
        count++;

        return true;
    }

    public Discount getDiscount(String discountId) {

        if (discountId == null || discountId.trim().isEmpty()) {
            return null;
        }

        discountId = discountId.trim();

        for (int i = 0; i < count; i++) {

            if (discounts[i].getDiscountId()
                    .equalsIgnoreCase(discountId)) {

                return discounts[i];
            }
        }

        return null;
    }

    public boolean deactivateDiscount(String discountId)
        throws InvalidDiscountException {

        Discount discount = getDiscount(discountId);

        if (discount == null) {
            throw new InvalidDiscountException("Discount not found!");
        }

        discount.setActive(false);
        return true;
    }

    public double calculateItemDiscount(String foodId, double subtotal) {
         
        if (foodId == null || foodId.trim().isEmpty()
                || subtotal <= 0
                || Double.isNaN(subtotal)
                || Double.isInfinite(subtotal)) {
            return 0;
        }

        foodId = foodId.trim();

        double totalDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && discount.getType().equalsIgnoreCase("ITEM")
                    && (foodId.equalsIgnoreCase(
                            discount.getFoodId() == null
                                    ? ""
                                    : discount.getFoodId())
                        || "ALL".equalsIgnoreCase(discount.getFoodId()))) {

                totalDiscount += discount.calculateDiscount(subtotal);
            }
        }

        return Math.round(
                Math.min(totalDiscount, subtotal) * 100.0
        ) / 100.0;
    }

    public double calculateBundleDiscount(double bundleAmount) {
        
        if (bundleAmount <= 0
                || Double.isNaN(bundleAmount)
                || Double.isInfinite(bundleAmount)) {
            return 0;
        }

        double totalDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && discount.getType().equalsIgnoreCase("BUNDLE")) {

                totalDiscount += discount.calculateDiscount(bundleAmount);
            }
        }

        return Math.round(
                Math.min(totalDiscount, bundleAmount) * 100.0
        ) / 100.0;
    }

    public double calculateOrderDiscount(double orderTotal) {

        if (orderTotal <= 0
                || Double.isNaN(orderTotal)
                || Double.isInfinite(orderTotal)) {
            return 0;
        }

        double bestDiscount = 0;

        for (int i = 0; i < count; i++) {

            Discount discount = discounts[i];

            if (discount.isActive()
                    && (discount.getType().equalsIgnoreCase("ORDER")
                    || discount.getType().equalsIgnoreCase("FIXED"))) {

                double currentDiscount =
                        discount.calculateDiscount(orderTotal);

                if (currentDiscount > bestDiscount) {
                    bestDiscount = currentDiscount;
                }
            }
        }

        return Math.round(bestDiscount * 100.0) / 100.0;
    }

    public void clearDiscounts() {
        for (int i = 0; i < count; i++) {
            discounts[i] = null;
        }
        count = 0;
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