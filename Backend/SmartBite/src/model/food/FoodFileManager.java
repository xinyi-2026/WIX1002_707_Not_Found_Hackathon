
package model.food;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;

public class FoodFileManager {

    private String fileName;

    public FoodFileManager(String fileName) {
        this.fileName = fileName;
    }

    // Save all foods
    public void saveFoods(FoodManager foodManager)
            throws IOException {

        FileWriter writer = new FileWriter(fileName);

        for (int i = 0; i < foodManager.getCount(); i++) {

            Food food = foodManager.getFood(i);

            if (food != null) {

                writer.write(
                        food.getFoodId() + "|" +
                        food.getName() + "|" +
                        food.getDescription() + "|" +
                        food.getCategory() + "|" +
                        food.getPrice() + "|" +
                        food.isAvailable()
                );

                writer.write(System.lineSeparator());
            }
        }

        writer.close();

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

        Scanner scanner = new Scanner(file);

        while (scanner.hasNextLine()) {

            String line = scanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 6) {
                System.out.println("Invalid food record skipped.");
                continue;
            }

            try {

                Food food = new Food(
                        data[0],
                        data[1],
                        data[2],
                        data[3],
                        Double.parseDouble(data[4]),
                        Boolean.parseBoolean(data[5])
                );

                foodManager.addFood(food);

            } catch (InvalidFoodException |
                     DuplicateFoodException |
                     NumberFormatException e) {

                System.out.println(
                        "Food record skipped: " + e.getMessage()
                );
            }
        }

        scanner.close();

        System.out.println("Foods loaded successfully!");
    }
}
