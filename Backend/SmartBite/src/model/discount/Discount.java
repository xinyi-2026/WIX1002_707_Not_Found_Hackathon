package model.discount;

public class Discount {

    private String discountId;
    private String name;
    private String type;
    private double discountValue;
    private String foodId;
    private double minimumSpend;
    private boolean active;

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    double minimumSpend, boolean active) {
        
        if (discountId == null || discountId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Discount ID cannot be empty!"
            );
        }

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Discount name cannot be empty!"
            );
        }

        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Discount type cannot be empty!"
            );
        }

        if (discountValue <= 0 || discountValue > 100
                || Double.isNaN(discountValue)
                || Double.isInfinite(discountValue)) {
            throw new IllegalArgumentException(
                    "Discount value must be between 0 and 100!"
            );
        }

        if (minimumSpend < 0
                || Double.isNaN(minimumSpend)
                || Double.isInfinite(minimumSpend)) {
            throw new IllegalArgumentException(
                    "Invalid minimum spend!"
            );
        }
        
        String validType = type.trim().toUpperCase();

        if (!validType.equals("ITEM")
                && !validType.equals("BUNDLE")
                && !validType.equals("ORDER")) {

            throw new IllegalArgumentException(
                    "Invalid discount type!"
            );
        }

        this.discountId = discountId.trim();
        this.name = name.trim();
        this.type = type.trim().toUpperCase();
        this.discountValue = discountValue;
        this.foodId = (foodId == null || foodId.trim().isEmpty())
                ? null : foodId.trim();
        this.minimumSpend = minimumSpend;
        this.active = active;
    }

    public String getDiscountId() {
        return discountId;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public String getFoodId() {
        return foodId;
    }

    public double getMinimumSpend() {
        return minimumSpend;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public double calculateDiscount(double amount) {

        if (!active || amount <= 0
                || amount < minimumSpend
                || Double.isNaN(amount)
                || Double.isInfinite(amount)) {
            return 0;
        }

        double discount = amount * discountValue / 100.0;

        return Math.round(discount * 100.0) / 100.0;
    }

    public void displayDiscount() {
        System.out.println("Discount ID: " + discountId);
        System.out.println("Name: " + name);
        System.out.println("Type: " + type);
        System.out.println("Discount: " + discountValue + "%");
        System.out.println("Minimum Spend: RM" + minimumSpend);
        System.out.println("Active: " + active);
    }
}