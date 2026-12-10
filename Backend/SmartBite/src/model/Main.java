
package model;

import model.user.*;
import model.food.*;
import model.inventory.*;
import model.order.*;
import model.pickup.*;
import model.reward.*;
import model.discount.*;
import java.io.IOException;
import model.api.ApiServer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import model.exceptions.InvalidPickupException;
import model.storage.SupabaseStorage;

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
        PickupManager pickupManager = new PickupManager(300);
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

        System.out.println("Pickup file location: " +
            new java.io.File("pickup_slots.txt").getAbsolutePath());

        RewardFileManager rewardFileManager =
                new RewardFileManager("rewards.txt");

        DiscountFileManager discountFileManager =
                new DiscountFileManager("discounts.txt");
        
        // Synchronize TXT files with Supabase before loading data.
        String[] dataFiles = {
            "users.txt",
            "foods.txt",
            "ingredients.txt",
            "food_ingredients.txt",
            "orders.txt",
            "order_items.txt",
            "pickup_slots.txt",
            "rewards.txt",
            "discounts.txt"
        };

        SupabaseStorage.syncFiles(dataFiles);

        // Load data in dependency order
        System.out.println("\n===== LOADING SAVED DATA =====");

        userFileManager.loadUsers(userManager);

        foodFileManager.loadFoods(foodManager);

        ingredientFileManager.loadIngredients(ingredientManager);

        relationshipFileManager.loadRelationships(
                foodIngredientManager
        );

        pickupFileManager.loadPickupSlots(pickupManager);

        // Keep only pickup slots within the next 7 days.
        LocalDate today = LocalDate.now();

        boolean oldSlotsRemoved =
                pickupManager.removeSlotsOutsideDateRange(
                        today,
                        today.plusDays(6)
                );

        // Save the cleaned pickup slot list.
        if (oldSlotsRemoved) {
            pickupFileManager.savePickupSlots(pickupManager);
        }

        // Generate missing pickup slots.
        generatePickupSlots(pickupManager, pickupFileManager);

        orderFileManager.loadOrders(
                orderManager, foodManager
        );

        rewardFileManager.loadRewards(rewardManager);

        discountFileManager.loadDiscounts(discountManager);

        System.out.println("\n===== DATA LOADING COMPLETED =====");

        System.out.println("\n================================");
        System.out.println("   SMARTBITE BACKEND READY");
        System.out.println("================================");
        
        String portEnv = System.getenv("PORT");

        int port = (portEnv == null || portEnv.isEmpty())
                ? 8080
                : Integer.parseInt(portEnv);

        ApiServer apiServer = new ApiServer(
            port,
            userManager,
            foodManager,
            ingredientManager,
            foodIngredientManager,
            orderManager,
            orderFileManager,
            pickupManager,
            pickupFileManager,
            rewardManager,
            rewardFileManager,
            discountManager,
            discountFileManager
        );
        apiServer.start();
    }
    
        private static void generatePickupSlots(
            PickupManager manager,
            PickupFileManager fileManager) throws IOException {

        LocalDate today = LocalDate.now();
        boolean slotsGenerated = false;

        // Generate slots for today and the next 6 days.
        for (int day = 0; day < 7; day++) {

            LocalDate date = today.plusDays(day);

            String dateString = date.toString();
            String dateId = date.format(
                    DateTimeFormatter.BASIC_ISO_DATE
            );

            int slotNumber = 1;

            // 9:00 AM to 5:00 PM, every 15 minutes.
            for (int start = 9 * 60; start < 17 * 60; start += 15) {

                int end = start + 15;

                String time = String.format(
                        "%02d:%02d-%02d:%02d",
                        start / 60,
                        start % 60,
                        end / 60,
                        end % 60
                );

                boolean exists = false;

                // Preserve existing slots and bookings.
                for (int i = 0; i < manager.getCount(); i++) {

                    PickupSlot existing = manager.getSlot(i);

                    if (existing.getDate().equals(dateString)
                            && existing.getTime().equals(time)) {
                        exists = true;
                        break;
                    }
                }

                if (!exists) {

                    String slotId = String.format(
                            "P%s%02d",
                            dateId,
                            slotNumber
                    );

                    try {
                        manager.addSlot(
                                new PickupSlot(
                                        slotId,
                                        dateString,
                                        time,
                                        10
                                )
                        );

                        slotsGenerated = true;

                    } catch (InvalidPickupException e) {
                        throw new IllegalStateException(
                                "Unable to generate pickup slot: "
                                + e.getMessage()
                        );
                    }
                }

                slotNumber++;
            }
        }

        // Persist generated slots.
        if (slotsGenerated) {
            fileManager.savePickupSlots(manager);
            System.out.println(
                    "Pickup slots generated successfully!"
            );
        }
    }
}
