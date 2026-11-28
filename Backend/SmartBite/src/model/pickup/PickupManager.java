package model.pickup;

import model.exceptions.InvalidPickupException;

public class PickupManager {

    private PickupSlot[] slots;
    private int count;

    public PickupManager(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!");
        }

        slots = new PickupSlot[capacity];
        count = 0;
    }

    public boolean addSlot(PickupSlot slot)
            throws InvalidPickupException {

        if (slot == null) {
            throw new InvalidPickupException("Pickup slot cannot be null!");
        }

        if (slot.getSlotId() == null
                || slot.getSlotId().trim().isEmpty()) {
            throw new InvalidPickupException("Invalid slot ID!");
        }

        if (slot.getCapacity() <= 0) {
            throw new InvalidPickupException("Invalid slot capacity!");
        }

        if (count >= slots.length) {
            throw new InvalidPickupException("Pickup slot list is full!");
        }
        
        if (slot.getDate() == null
        || slot.getDate().trim().isEmpty()) {

            throw new InvalidPickupException(
                    "Invalid pickup date!"
            );
        }

        if (slot.getTime() == null
                || slot.getTime().trim().isEmpty()) {

            throw new InvalidPickupException(
                    "Invalid pickup time!"
            );
        }

        for (int i = 0; i < count; i++) {
            if (slots[i].getSlotId().equalsIgnoreCase(
                slot.getSlotId().trim())) {

            throw new InvalidPickupException(
                    "Duplicate slot ID!"
            );
            }
        }

        slots[count] = slot;
        count++;

        return true;
    }

    public PickupSlot getSlot(String slotId) {

        if (slotId == null || slotId.trim().isEmpty()) {
            return null;
        }
        

        slotId = slotId.trim();

        for (int i = 0; i < count; i++) {

            if (slots[i].getSlotId()
                    .equalsIgnoreCase(slotId)) {

                return slots[i];
            }
        }

        return null;
    }

    public boolean bookPickup(String slotId)
            throws InvalidPickupException {
        
        if (slotId == null || slotId.trim().isEmpty()) {
            throw new InvalidPickupException(
                    "Pickup slot ID cannot be empty!"
            );
        }

        PickupSlot slot = getSlot(slotId);

        if (slot == null) {
            throw new InvalidPickupException("Pickup slot not found!");
        }

        if (!slot.bookSlot()) {
            throw new InvalidPickupException("Pickup slot is full!");
        }

        return true;
    }

    public boolean cancelPickup(String slotId)
            throws InvalidPickupException {
        
        if (slotId == null || slotId.trim().isEmpty()) {
            throw new InvalidPickupException(
                    "Pickup slot ID cannot be empty!"
            );
        }

        PickupSlot slot = getSlot(slotId);

        if (slot == null) {
            throw new InvalidPickupException("Pickup slot not found!");
        }

        if (!slot.cancelBooking()) {
            throw new InvalidPickupException("No booking to cancel!");
        }

        return true;
    }

    public void displaySlots() {

        System.out.println("===== PICKUP SLOTS =====");

        for (int i = 0; i < count; i++) {
            System.out.println("-------------------------");
            slots[i].displaySlot();
        }
    }

    public int getCount() {
        return count;
    }
    
    // Get pickup slot by index
    public PickupSlot getSlot(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return slots[index];
    }
    
    public boolean updateCapacity(String slotId, int newCapacity) {

        PickupSlot slot = getSlot(slotId);

        if (slot == null) {
            return false;
        }

        slot.setCapacity(newCapacity);

        return true;
    }
}