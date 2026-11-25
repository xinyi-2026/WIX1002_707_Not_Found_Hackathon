
package model;

import model.user.*;
import model.food.*;
import model.inventory.*;
import model.order.*;
import model.pickup.*;
import model.reward.*;
import model.discount.*;
import java.io.IOException;

public class Main {

    public static void main(String[] args) throws IOException{

        System.out.println("================================");
        System.out.println("       SMARTBITE BACKEND");
        System.out.println("================================");

        // Create managers
        UserManager userManager = new UserManager(100);
        FoodManager foodManager = new FoodManager(100);
        IngredientManager ingredientManager =
                new IngredientManager(100);

        FoodIngredientManager foodIngredientManager =
                new FoodIngredientManager(
                        200, foodManager, ingredientManager
                );

        OrderManager orderManager = new OrderManager(200);
        PickupManager pickupManager = new PickupManager(200);
        RewardManager rewardManager = new RewardManager(100);
        DiscountManager discountManager = new DiscountManager(100);

        // Create file managers
        UserFileManager userFileManager =
                new UserFileManager("users.txt");

        FoodFileManager foodFileManager =
                new FoodFileManager("foods.txt");

        IngredientFileManager ingredientFileManager =
                new IngredientFileManager("ingredients.txt");

        FoodIngredientFileManager relationshipFileManager =
                new FoodIngredientFileManager("food_ingredients.txt");

        OrderFileManager orderFileManager =
                new OrderFileManager(
                        "orders.txt", "order_items.txt"
                );

        PickupFileManager pickupFileManager =
                new PickupFileManager("pickup_slots.txt");

        RewardFileManager rewardFileManager =
                new RewardFileManager("rewards.txt");

        DiscountFileManager discountFileManager =
                new DiscountFileManager("discounts.txt");

        // Load data in dependency order
        System.out.println("\n===== LOADING SAVED DATA =====");

        userFileManager.loadUsers(userManager);

        foodFileManager.loadFoods(foodManager);

        ingredientFileManager.loadIngredients(ingredientManager);

        relationshipFileManager.loadRelationships(
                foodIngredientManager
        );

        pickupFileManager.loadPickupSlots(pickupManager);

        orderFileManager.loadOrders(
                orderManager, foodManager
        );

        rewardFileManager.loadRewards(rewardManager);

        discountFileManager.loadDiscounts(discountManager);

        System.out.println("\n===== DATA LOADING COMPLETED =====");

        // Display loaded data counts
        System.out.println("Total Users: " + userManager.getCount());
        System.out.println("Total Foods: " + foodManager.getCount());
        System.out.println("Total Ingredients: "
                + ingredientManager.getCount());
        System.out.println("Total Food Relationships: "
                + foodIngredientManager.getCount());
        System.out.println("Total Orders: " + orderManager.getCount());
        System.out.println("Total Pickup Slots: "
                + pickupManager.getCount());
        System.out.println("Total Reward Accounts: "
                + rewardManager.getCount());
        System.out.println("Total Discounts: "
                + discountManager.getCount());

        System.out.println("\n================================");
        System.out.println("   SMARTBITE BACKEND READY");
        System.out.println("================================");
    }
}
