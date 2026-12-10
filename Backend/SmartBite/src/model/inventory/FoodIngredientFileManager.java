
package model.inventory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.exceptions.InvalidFoodException;
import model.exceptions.InvalidIngredientException;
import model.storage.SupabaseStorage;

public class FoodIngredientFileManager {

    private String fileName;

    public FoodIngredientFileManager(String fileName) {
        this.fileName = fileName;
    }

    // Save all food-ingredient relationships
    public void saveRelationships(FoodIngredientManager manager)
        throws IOException {

        if (manager == null) {
            throw new IllegalArgumentException(
                    "Food ingredient manager cannot be null!"
            );
        }

        try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < manager.getCount(); i++) {

                FoodIngredient relationship =
                        manager.getFoodIngredient(i);

                if (relationship != null) {

                    writer.write(
                            relationship.getFoodId() + "|" +
                            relationship.getIngredientId() + "|" +
                            relationship.getQuantityRequired()
                    );

                    writer.write(System.lineSeparator());
                }
            }
            
            SupabaseStorage.uploadFile(fileName);
        }

        System.out.println(
                "Food ingredient relationships saved successfully!"
        );
    }
    // Load all food-ingredient relationships
    public void loadRelationships(FoodIngredientManager manager)
            throws IOException {

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println(
                    "Relationship file not found. Starting empty."
            );
            return;
        }

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

            String line = scanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 3) {
                System.out.println(
                        "Invalid relationship record skipped."
                );
                continue;
            }

            try {

                FoodIngredient relationship =
                        new FoodIngredient(
                                data[0],
                                data[1],
                                Double.parseDouble(data[2])
                        );

                manager.addFoodIngredient(relationship);
                System.out.println("Relationship loaded: " + relationship.getIngredientId());

            } catch (InvalidFoodException |
                    InvalidIngredientException |
                    NumberFormatException e) {

                System.out.println(
                        "Relationship record skipped: " +
                        e.getMessage()
                );
            }
        }

        System.out.println(
                "Food ingredient relationships loaded successfully!"
        );
        }
    }
}
