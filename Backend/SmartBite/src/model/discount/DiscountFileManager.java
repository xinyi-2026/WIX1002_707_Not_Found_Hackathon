
package model.discount;

import model.exceptions.InvalidDiscountException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.storage.SupabaseStorage;

public class DiscountFileManager {

    private String fileName;

    public DiscountFileManager(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("File name cannot be empty!");
        }
        this.fileName = fileName.trim();
    }

    public void saveDiscounts(DiscountManager manager) {

        if (manager == null) {
            throw new IllegalArgumentException(
                    "Discount manager cannot be null!");
        }

        try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < manager.getCount(); i++) {

                Discount d = manager.getDiscountByIndex(i);

                writer.write(
                        d.getDiscountId() + "|"
                        + d.getName() + "|"
                        + d.getType() + "|"
                        + d.getDiscountValue() + "|"
                        + (d.getFoodId() == null ? "" : d.getFoodId()) + "|"
                        + d.getMinimumSpend() + "|"
                        + d.isActive() + "|"
                        + d.getItemIds() + "|"
                        + d.getBundlePrice() + "|"
                        + d.getMaxDiscount() + "|"
                        + d.getStartDate() + "|"
                        + d.getEndDate() + "\n"
                );
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to save discounts: " + e.getMessage(), e);
        }
        
        try {
            SupabaseStorage.uploadFile(fileName);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to upload discounts: "
                    + e.getMessage(), e);
        }
    }

    public void loadDiscounts(DiscountManager manager) {

        if (manager == null) {
            throw new IllegalArgumentException(
                    "Discount manager cannot be null!");
        }

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println("Discount file does not exist yet!");
            return;
        }

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine();

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("\\|", -1);

                if (data.length != 7
                        && data.length != 10
                        && data.length != 12) {
                    continue;
                }

                try {

                    String itemIds =
                            data.length >= 10 ? data[7] : "";

                    double bundlePrice =
                            data.length >= 10
                            ? Double.parseDouble(data[8]) : 0.0;

                    double maxDiscount =
                            data.length >= 10
                            ? Double.parseDouble(data[9]) : 0.0;

                    String startDate =
                            data.length == 12 ? data[10] : "";

                    String endDate =
                            data.length == 12 ? data[11] : "";

                    Discount discount = new Discount(
                            data[0],
                            data[1],
                            data[2],
                            Double.parseDouble(data[3]),
                            data[4].isEmpty() ? null : data[4],
                            itemIds,
                            bundlePrice,
                            Double.parseDouble(data[5]),
                            maxDiscount,
                            Boolean.parseBoolean(data[6]),
                            startDate,
                            endDate
                    );

                    manager.addDiscount(discount);

                } catch (InvalidDiscountException
                        | IllegalArgumentException e) {

                    System.err.println(
                            "Skipping invalid discount record: " + data[0]);
                }
            }

        } catch (IOException e) {
            System.out.println(
                    "Error loading discounts: " + e.getMessage());
        }
    }
}
