public class FoodManager {

    private Food[] foods;
    private int foodCount;

    public FoodManager() {
        foods = new Food[100];
        foodCount = 0;
    }

    public boolean addFood(Food food) {

        if (foodCount >= foods.length) {
            return false;
        }

        if (searchFood(food.getFoodID()) != null) {
            return false;
        }

        foods[foodCount] = food;
        foodCount++;

        return true;
    }

    public Food searchFood(String foodID) {

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodID().equals(foodID)) {
                return foods[i];
            }
        }

        return null;
    }

    public boolean updateFood(String foodID, String newName, double newPrice, String newCategory) {

        Food food = searchFood(foodID);

        if (food == null || newPrice < 0) {
            return false;
        }

        food.setFoodName(newName);
        food.setPrice(newPrice);
        food.setCategory(newCategory);

        return true;
    }

    public boolean deleteFood(String foodID) {

        int index = -1;

        for (int i = 0; i < foodCount; i++) {

            if (foods[i].getFoodID().equals(foodID)) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            return false;
        }

        for (int i = index; i < foodCount - 1; i++) {
            foods[i] = foods[i + 1];
        }

        foodCount--;
        foods[foodCount] = null;

        return true;
    }

    public void loadFoods(FileManager fileManager) {
        foodCount = fileManager.loadFoods(foods);
    }

    public void saveFoods(FileManager fileManager) {
        fileManager.saveFoods(foods, foodCount);
    }

    public void displayFoods() {

        for (int i = 0; i < foodCount; i++) {

            Food food = foods[i];

            System.out.println("Food ID: " + food.getFoodID());
            System.out.println("Name: " + food.getFoodName());
            System.out.println("Price: RM" + food.getPrice());
            System.out.println("Category: " + food.getCategory());
            System.out.println("Available: " + food.isAvailable());
            System.out.println("----------------");
        }
    }

    public int getFoodCount() {
        return foodCount;
    }

    public Food[] getFoods() {
        return foods;
    }
}