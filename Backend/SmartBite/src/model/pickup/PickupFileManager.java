
package model.pickup;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

import model.exceptions.InvalidPickupException;
import model.storage.SupabaseStorage;

public class PickupFileManager {

    private String fileName;

    public PickupFileManager(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "File name cannot be empty!"
            );
        }

        this.fileName = fileName.trim();
    }

    // Save all pickup slots
    public void savePickupSlots(PickupManager manager)
            throws IOException {
        
        if (manager == null) {
            throw new IllegalArgumentException(
                    "Pickup manager cannot be null!"
            );
        }

        try (FileWriter writer = new FileWriter(fileName)) {

        for (int i = 0; i < manager.getCount(); i++) {

            PickupSlot slot = manager.getSlot(i);

            if (slot != null) {

                writer.write(
                        slot.getSlotId() + "|" +
                        slot.getDate() + "|" +
                        slot.getTime() + "|" +
                        slot.getCapacity() + "|" +
                        slot.getBookedOrders()
                );

                writer.write(System.lineSeparator());
            }
        }

        }
        
        SupabaseStorage.uploadFile(fileName);

        System.out.println("Pickup slots saved successfully!");
    }

    // Load all pickup slots
    public void loadPickupSlots(PickupManager manager)
            throws IOException {
        
        if (manager == null) {
            throw new IllegalArgumentException(
                    "Pickup manager cannot be null!"
            );
        }

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println(
                    "Pickup file not found. Starting empty."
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
                        "Invalid pickup record skipped."
                );
                continue;
            }

            try {

                String slotId = data[0];
                String date = data[1];
                String time = data[2];
                
                if (slotId.trim().isEmpty()
                        || date.trim().isEmpty()
                        || time.trim().isEmpty()) {

                    throw new IllegalArgumentException(
                            "Pickup ID, date or time cannot be empty!"
                    );
                }

                int capacity = Integer.parseInt(data[3]);
                int bookedOrders = Integer.parseInt(data[4]);

                if (capacity <= 0 ||
                    bookedOrders < 0 ||
                    bookedOrders > capacity) {

                    throw new IllegalArgumentException(
                            "Invalid pickup capacity or booking count!"
                    );
                }

                PickupSlot slot = new PickupSlot(
                        slotId,
                        date,
                        time,
                        capacity
                );

                // Restore previous bookings
                for (int i = 0; i < bookedOrders; i++) {

                    if (!slot.bookSlot()) {
                        break;
                    }
                }

                manager.addSlot(slot);

            } catch (InvalidPickupException |
                IllegalArgumentException e) {

                System.out.println(
                        "Pickup record skipped: " +
                        e.getMessage()
                );
            }
        }
        }

        System.out.println("Pickup slots loaded successfully!");
    }
}
