package model.food;

public class Food {

    private String foodId;
    private String name;
    private String description;
    private String category;
    private double price;
    private boolean available;

    public Food(String foodId, String name,
                String description, String category,
                double price, boolean available) {

        this.foodId = foodId;
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.available = available;
    }

    public String getFoodId() {
        return foodId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void displayFood() {
        System.out.println("Food ID: " + foodId);
        System.out.println("Name: " + name);
        System.out.println("Description: " + description);
        System.out.println("Category: " + category);
        System.out.println("Price: RM" + price);
        System.out.println("Available: " + available);
    }
}
