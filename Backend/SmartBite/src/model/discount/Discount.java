package model.discount;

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

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    double minimumSpend, boolean active) {
        this(discountId, name, type, discountValue, foodId,
                "", 0.0, minimumSpend, 0.0, active);
    }

    public Discount(String discountId, String name, String type,
                    double discountValue, String foodId,
                    String itemIds, double bundlePrice,
                    double minimumSpend, double maxDiscount,
                    boolean active) {

        if (discountId == null || discountId.trim().isEmpty()
                || name == null || name.trim().isEmpty()
                || type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid discount details!");
        }

        String validType = type.trim().toUpperCase();
        if (!validType.equals("ITEM") && !validType.equals("BUNDLE")
                && !validType.equals("ORDER")) {
            throw new IllegalArgumentException("Invalid discount type!");
        }

        if (discountValue < 0 || discountValue > 100
                || Double.isNaN(discountValue)
                || Double.isInfinite(discountValue)) {
            throw new IllegalArgumentException("Discount value must be between 0 and 100!");
        }

        if (minimumSpend < 0 || maxDiscount < 0 || bundlePrice < 0
                || Double.isNaN(minimumSpend) || Double.isInfinite(minimumSpend)
                || Double.isNaN(maxDiscount) || Double.isInfinite(maxDiscount)
                || Double.isNaN(bundlePrice) || Double.isInfinite(bundlePrice)) {
            throw new IllegalArgumentException("Invalid discount amount!");
        }

        if ((validType.equals("ITEM") || validType.equals("ORDER"))
                && discountValue <= 0) {
            throw new IllegalArgumentException("Percentage discount must be greater than zero!");
        }

        if (validType.equals("BUNDLE")
                && (itemIds == null || itemIds.trim().isEmpty()
                    || bundlePrice <= 0)) {
            throw new IllegalArgumentException("Bundle requires item IDs and a bundle price!");
        }

        this.discountId = discountId.trim();
        this.name = name.trim();
        this.type = validType;
        this.discountValue = discountValue;
        this.foodId = (foodId == null || foodId.trim().isEmpty()) ? null : foodId.trim();
        this.itemIds = itemIds == null ? "" : itemIds.trim();
        this.bundlePrice = bundlePrice;
        this.minimumSpend = minimumSpend;
        this.maxDiscount = maxDiscount;
        this.active = active;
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
    public void setActive(boolean active) { this.active = active; }

    public double calculateDiscount(double amount) {
        if (!active || amount <= 0 || amount < minimumSpend
                || Double.isNaN(amount) || Double.isInfinite(amount)) return 0;
        double discount = amount * discountValue / 100.0;
        if (maxDiscount > 0) discount = Math.min(discount, maxDiscount);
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
