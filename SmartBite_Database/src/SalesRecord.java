public class SalesRecord {

    private String foodID;
    private String foodName;
    private int quantitySold;
    private double totalRevenue;

    public SalesRecord(String foodID, String foodName, int quantitySold, double totalRevenue) {

        this.foodID = foodID;
        this.foodName = foodName;
        this.quantitySold = quantitySold;
        this.totalRevenue = totalRevenue;
    }

    public String getFoodID() {
        return foodID;
    }

    public String getFoodName() {
        return foodName;
    }

    public int getQuantitySold() {
        return quantitySold;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }
}