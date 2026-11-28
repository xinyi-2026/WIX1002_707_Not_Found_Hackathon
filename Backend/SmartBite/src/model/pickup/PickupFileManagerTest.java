
package model.pickup;

import java.io.IOException;
import model.exceptions.InvalidPickupException;

public class PickupFileManagerTest {

    public static void main(String[] args)
        throws InvalidPickupException {

        try {

            // Step 1: Create original pickup manager
            PickupManager manager = new PickupManager(10);

            manager.addSlot(
                    new PickupSlot(
                            "P001",
                            "2026-11-26",
                            "12:00-12:15",
                            10
                    )
            );

            manager.addSlot(
                    new PickupSlot(
                            "P002",
                            "2026-11-26",
                            "12:15-12:30",
                            10
                    )
            );

            // Step 2: Make bookings
            manager.bookPickup("P001");
            manager.bookPickup("P001");
            manager.bookPickup("P001");

            manager.bookPickup("P002");

            // Step 3: Save pickup slots
            PickupFileManager fileManager =
                    new PickupFileManager("pickup_slots.txt");

            System.out.println("===== SAVE PICKUP SLOTS =====");

            fileManager.savePickupSlots(manager);

            // Step 4: Create a new empty manager
            PickupManager newManager = new PickupManager(10);

            // Step 5: Load saved pickup slots
            System.out.println("\n===== LOAD PICKUP SLOTS =====");

            fileManager.loadPickupSlots(newManager);

            // Step 6: Display loaded slots
            System.out.println("\n===== LOADED PICKUP SLOTS =====");

            newManager.displaySlots();

            // Step 7: Check booking count
            System.out.println("\n===== TEST BOOKING COUNT =====");

            PickupSlot slot = newManager.getSlot("P001");

            System.out.println(
                    "P001 Booked Orders: " +
                    slot.getBookedOrders()
            );

            System.out.println(
                    "P001 Available Capacity: " +
                    slot.getAvailableCapacity()
            );

        } catch (IOException | InvalidPickupException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
