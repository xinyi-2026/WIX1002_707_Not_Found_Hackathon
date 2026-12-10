
package model.food;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;
import model.storage.SupabaseStorage;

public class FoodFileManager {

    private String fileName;

    public FoodFileManager(String fileName) {
        this.fileName = fileName;
    }

    // Save all foods
    public void saveFoods(FoodManager foodManager)
        throws IOException {

        if (foodManager == null) {
            throw new IllegalArgumentException(
                    "Food manager cannot be null!"
            );
        }

        try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < foodManager.getCount(); i++) {

                Food food = foodManager.getFood(i);

                if (food != null) {

                    writer.write(
                            food.getFoodId() + "|" +
                            food.getName() + "|" +
                            food.getDescription() + "|" +
                            food.getCategory() + "|" +
                            food.getPrice() + "|" +
                            food.isAvailable() + "|" +
                            food.isManualAvailable() + "|" +
                            food.isStockAvailable()
                    );

                    writer.write(System.lineSeparator());
                }
            }
            SupabaseStorage.uploadFile(fileName);
        }

        System.out.println("Foods saved successfully!");
    }

    // Load foods
    public void loadFoods(FoodManager foodManager)
            throws IOException {

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println("Food file not found. Starting empty.");
            return;
        }

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

            String line = scanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 6 && data.length != 8) {
                System.out.println("Invalid food record skipped.");
                continue;
            }

            try {

                boolean manualAvailable;
                boolean stockAvailable;

                if (data.length == 8) {
                    manualAvailable = Boolean.parseBoolean(data[6]);
                    stockAvailable = Boolean.parseBoolean(data[7]);
                } else {
                    // Support old 6-field records
                    manualAvailable = Boolean.parseBoolean(data[5]);
                    stockAvailable = true;
                }

                Food food = new Food(
                        data[0],
                        data[1],
                        data[2],
                        data[3],
                        Double.parseDouble(data[4]),
                        manualAvailable
                );

                food.setManualAvailable(manualAvailable);
                food.setStockAvailable(stockAvailable);

                foodManager.addFood(food);

            } catch (InvalidFoodException |
                     DuplicateFoodException |
                     NumberFormatException e) {

                System.out.println(
                        "Food record skipped: " + e.getMessage()
                );
            }
        }
        }

        System.out.println("Foods loaded successfully!");
    }
}
