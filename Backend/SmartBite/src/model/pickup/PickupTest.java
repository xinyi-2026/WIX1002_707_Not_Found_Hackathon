package model.pickup;

import model.exceptions.InvalidPickupException;

public class PickupTest {

    public static void main(String[] args)
        throws InvalidPickupException {

        PickupManager manager = new PickupManager(10);

        try {
            System.out.println("===== TEST 1: ADD PICKUP SLOT =====");

            PickupSlot slot = new PickupSlot(
                    "P001", "2026-11-26",
                    "12:00 - 12:15", 10
            );

            manager.addSlot(slot);

            System.out.println("Pickup slot added successfully!");
            System.out.println("Total slots: " + manager.getCount());

            System.out.println("\n===== TEST 2: BOOK PICKUP =====");

            manager.bookPickup("P001");

            System.out.println("Pickup booked successfully!");
            System.out.println("Booked orders: "
                    + manager.getSlot("P001").getBookedOrders());

            System.out.println("\n===== TEST 3: BOOK MULTIPLE ORDERS =====");

            for (int i = 0; i < 9; i++) {
                manager.bookPickup("P001");
            }

            System.out.println("Booked orders: "
                    + manager.getSlot("P001").getBookedOrders());

            System.out.println("Available capacity: "
                    + manager.getSlot("P001").getAvailableCapacity());

            System.out.println("\n===== TEST 4: FULL PICKUP SLOT =====");

            System.out.println("Is slot full: "
                    + manager.getSlot("P001").isFull());

            try {
                manager.bookPickup("P001");
            } catch (InvalidPickupException e) {
                System.out.println("Error: " + e.getMessage());
            }

            System.out.println("\n===== TEST 5: CANCEL PICKUP =====");

            manager.cancelPickup("P001");

            System.out.println("Booking cancelled successfully!");
            System.out.println("Booked orders: "
                    + manager.getSlot("P001").getBookedOrders());

            System.out.println("Available capacity: "
                    + manager.getSlot("P001").getAvailableCapacity());

            System.out.println("\n===== TEST 6: DISPLAY PICKUP SLOTS =====");

            manager.displaySlots();

        } catch (InvalidPickupException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}