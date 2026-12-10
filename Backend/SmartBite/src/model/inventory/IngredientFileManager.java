
package model.inventory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.exceptions.InvalidIngredientException;
import model.storage.SupabaseStorage;

public class IngredientFileManager {

    private String fileName;

    public IngredientFileManager(String fileName) {
        this.fileName = fileName;
    }

    // Save all ingredients
    public void saveIngredients(IngredientManager manager)
        throws IOException {

        if (manager == null) {
            throw new IllegalArgumentException(
                    "Ingredient manager cannot be null!"
            );
        }

        try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < manager.getCount(); i++) {

                Ingredient ingredient = manager.getIngredient(i);

                if (ingredient != null) {

                    writer.write(
                            ingredient.getIngredientId() + "|" +
                            ingredient.getName() + "|" +
                            ingredient.getQuantity() + "|" +
                            ingredient.getUnit() + "|" +
                            ingredient.getReorderLevel()
                    );

                    writer.write(System.lineSeparator());
                }
            }
            
            SupabaseStorage.uploadFile(fileName);
            
        }

        System.out.println("Ingredients saved successfully!");
    }

    // Load all ingredients
    public void loadIngredients(IngredientManager manager)
            throws IOException {

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println(
                    "Ingredient file not found. Starting empty."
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

            if (data.length != 5) {
                System.out.println(
                        "Invalid ingredient record skipped."
                );
                continue;
            }

            try {

                Ingredient ingredient = new Ingredient(
                        data[0],
                        data[1],
                        Double.parseDouble(data[2]),
                        data[3],
                        Double.parseDouble(data[4])
                );

                manager.addIngredient(ingredient);

            } catch (InvalidIngredientException |
                NumberFormatException e) {

                System.out.println(
                        "Ingredient record skipped: " +
                        e.getMessage()
                );
            }
        }
    }

        System.out.println("Ingredients loaded successfully!");
    }
}
