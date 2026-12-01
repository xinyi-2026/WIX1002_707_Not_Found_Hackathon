
package model.discount;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Discount {

    private String discountId;
    private String name;
    private String type;
    private double discountValue;
    private String foodId;
    private String itemIds;
    private double bundlePrice;
    private double minimumSpend;
    private double maxDiscount;
    private boolean active;
    private String startDate;
    private String endDate;

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    double minimumSpend, boolean active) {

        this(discountId, name, type, discountValue, foodId,
                "", 0.0, minimumSpend, 0.0, active, "", "");
    }

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    String itemIds, double bundlePrice,
                    double minimumSpend, double maxDiscount,
                    boolean active) {

        this(discountId, name, type, discountValue, foodId,
                itemIds, bundlePrice, minimumSpend, maxDiscount,
                active, "", "");
    }

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    String itemIds, double bundlePrice,
                    double minimumSpend, double maxDiscount,
                    boolean active, String startDate, String endDate) {

        if (discountId == null || discountId.trim().isEmpty()
                || name == null || name.trim().isEmpty()
                || type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid discount details!");
        }

        String validType = type.trim().toUpperCase();

        if (!validType.equals("ITEM")
                && !validType.equals("BUNDLE")
                && !validType.equals("ORDER")
                && !validType.equals("FIXED")) {
            throw new IllegalArgumentException("Invalid discount type!");
        }

        if (discountValue < 0
                || Double.isNaN(discountValue)
                || Double.isInfinite(discountValue)) {
            throw new IllegalArgumentException("Invalid discount value!");
        }

        if (!validType.equals("FIXED") && discountValue > 100) {
            throw new IllegalArgumentException(
                    "Percentage discount cannot exceed 100%!");
        }

        if ((validType.equals("ITEM") || validType.equals("ORDER")
                || validType.equals("FIXED"))
                && discountValue <= 0) {
            throw new IllegalArgumentException(
                    "Discount value must be greater than zero!");
        }

        if (minimumSpend < 0 || maxDiscount < 0 || bundlePrice < 0
                || Double.isNaN(minimumSpend) || Double.isInfinite(minimumSpend)
                || Double.isNaN(maxDiscount) || Double.isInfinite(maxDiscount)
                || Double.isNaN(bundlePrice) || Double.isInfinite(bundlePrice)) {
            throw new IllegalArgumentException("Invalid discount amount!");
        }

        String safeStartDate = startDate == null ? "" : startDate.trim();
        String safeEndDate = endDate == null ? "" : endDate.trim();

        if (safeStartDate.isEmpty() != safeEndDate.isEmpty()) {
            throw new IllegalArgumentException(
                    "Both promotion dates must be provided together!");
        }

        if (!safeStartDate.isEmpty()) {
            try {
                LocalDate start = LocalDate.parse(safeStartDate);
                LocalDate end = LocalDate.parse(safeEndDate);

                if (end.isBefore(start)) {
                    throw new IllegalArgumentException(
                            "End date cannot be before start date!");
                }

            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(
                        "Promotion dates must use YYYY-MM-DD format!");
            }
        }

        this.discountId = discountId.trim();
        this.name = name.trim();
        this.type = validType;
        this.discountValue = discountValue;
        this.foodId = (foodId == null || foodId.trim().isEmpty())
                ? null : foodId.trim();
        this.itemIds = itemIds == null ? "" : itemIds.trim();
        this.bundlePrice = bundlePrice;
        this.minimumSpend = minimumSpend;
        this.maxDiscount = maxDiscount;
        this.active = active;
        this.startDate = safeStartDate;
        this.endDate = safeEndDate;
    }

    public String getDiscountId() { return discountId; }
    public String getName() { return name; }
    public String getType() { return type; }
    public double getDiscountValue() { return discountValue; }
    public String getFoodId() { return foodId; }
    public String getItemIds() { return itemIds; }
    public double getBundlePrice() { return bundlePrice; }
    public double getMinimumSpend() { return minimumSpend; }
    public double getMaxDiscount() { return maxDiscount; }
    public boolean isActive() { return active; }
    public String getStartDate() { return startDate; }
    public String getEndDate() { return endDate; }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isActiveOn(LocalDate date) {

        if (!active || date == null) {
            return false;
        }

        if (startDate.isEmpty() && endDate.isEmpty()) {
            return true;
        }

        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);

        return !date.isBefore(start) && !date.isAfter(end);
    }

    public double calculateDiscount(double amount) {

        if (!isActiveOn(LocalDate.now())
                || amount <= 0 || amount < minimumSpend
                || Double.isNaN(amount) || Double.isInfinite(amount)) {
            return 0;
        }

        double discount;

        if (type.equals("FIXED")) {
            discount = discountValue;
        } else {
            discount = amount * discountValue / 100.0;
        }

        if (maxDiscount > 0) {
            discount = Math.min(discount, maxDiscount);
        }

        discount = Math.min(discount, amount);

        return Math.round(discount * 100.0) / 100.0;
    }

    public void displayDiscount() {
        System.out.println("Discount ID: " + discountId);
        System.out.println("Name: " + name);
        System.out.println("Type: " + type);

        if (type.equals("FIXED")) {
            System.out.println("Discount: RM " + discountValue);
        } else {
            System.out.println("Discount: " + discountValue + "%");
        }

        System.out.println("Minimum Spend: RM " + minimumSpend);
        System.out.println("Start Date: " + startDate);
        System.out.println("End Date: " + endDate);
        System.out.println("Active: " + active);
    }
}
