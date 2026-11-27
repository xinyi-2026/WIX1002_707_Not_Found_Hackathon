public class Food {

    private String foodID;
    private String foodName;
    private double price;
    private String category;
    private boolean available;

    public Food(String foodID, String foodName, double price, String category, boolean available) {

        this.foodID = foodID;
        this.foodName = foodName;
        this.price = price;
        this.category = category;
        this.available = available;
    }

    public String getFoodID() {
        return foodID;
    }

    public String getFoodName() {
        return foodName;
    }

    public double getPrice() {
        return price;
    }

    public String getCategory() {
        return category;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setFoodName(String foodName) {
        this.foodName = foodName;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}