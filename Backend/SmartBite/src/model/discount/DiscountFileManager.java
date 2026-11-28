
package model.discount;

import model.exceptions.InvalidDiscountException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class DiscountFileManager {

    private String fileName;

    public DiscountFileManager(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "File name cannot be empty!"
            );
        }

        this.fileName = fileName.trim();
    }

    // Save discounts
    public void saveDiscounts(DiscountManager manager) {
        
        if (manager == null) {
            throw new IllegalArgumentException(
                    "Discount manager cannot be null!"
            );
        }

        try {
            try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < manager.getCount(); i++) {

                Discount discount = manager.getDiscountByIndex(i);

                writer.write(
                    discount.getDiscountId() + "|"
                    + discount.getName() + "|"
                    + discount.getType() + "|"
                    + discount.getDiscountValue() + "|"
                    + (discount.getFoodId() == null
                        ? "" : discount.getFoodId()) + "|"
                    + discount.getMinimumSpend() + "|"
                    + discount.isActive() + "\n"
                );
            }
            }

            System.out.println("Discounts saved successfully!");

        } catch (IOException e) {
            System.out.println("Error saving discounts: "
                    + e.getMessage());
        }
    }

    // Load discounts
    public void loadDiscounts(DiscountManager manager) {
        
        if (manager == null) {
            throw new IllegalArgumentException(
                    "Discount manager cannot be null!"
            );
        }

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println("Discount file does not exist yet!");
            return;
        }

        try {
            try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine();
                
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                String[] data = line.split("\\|", -1);

                if (data.length != 7) {
                    continue;
                }

                try {
                    String discountId = data[0];
                    String name = data[1];
                    String type = data[2];
                    double discountValue =
                            Double.parseDouble(data[3]);

                    String foodId = data[4].isEmpty()
                            ? null : data[4];

                    double minimumSpend =
                            Double.parseDouble(data[5]);

                    if (!data[6].equalsIgnoreCase("true")
                        && !data[6].equalsIgnoreCase("false")) {
                    continue;
                }

                boolean active = Boolean.parseBoolean(data[6]);

                    Discount discount = new Discount(
                            discountId,
                            name,
                            type,
                            discountValue,
                            foodId,
                            minimumSpend,
                            active
                    );

                    manager.addDiscount(discount);

                } catch (InvalidDiscountException |
                        IllegalArgumentException e) {
                    // Skip invalid or duplicate records
                }
            }
            }


            System.out.println("Discounts loaded successfully!");

        } catch (IOException e) {
            System.out.println("Error loading discounts: "
                    + e.getMessage());
        }
    }
}
