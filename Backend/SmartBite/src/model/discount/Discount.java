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

        this.discountId = discountId;
        this.name = name;
        this.type = type;
        this.discountValue = discountValue;
        this.foodId = foodId;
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

        if (!active || amount < minimumSpend || amount <= 0) {
            return 0;
        }

        // Discount value is a percentage
        return amount * discountValue / 100.0;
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