package model.pickup;

public class PickupSlot {

    private String slotId;
    private String date;
    private String time;
    private int capacity;
    private int bookedOrders;
    
    public PickupSlot(String slotId, String date,
                      String time, int capacity) {

        if (slotId == null || slotId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Slot ID cannot be empty!"
            );
        }

        if (date == null || date.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Date cannot be empty!"
            );
        }

        if (time == null || time.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Time cannot be empty!"
            );
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!"
            );
        }

        this.slotId = slotId.trim();
        this.date = date.trim();
        this.time = time.trim();
        this.capacity = capacity;
        this.bookedOrders = 0;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public int getCapacity() {
        return capacity;
    }
    
    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!");
        }

        if (capacity < bookedOrders) {
            throw new IllegalArgumentException(
                    "Capacity cannot be lower than booked orders!");
        }

        this.capacity = capacity;
    }

    public int getBookedOrders() {
        return bookedOrders;
    }

    public int getAvailableCapacity() {
        return Math.max(0, capacity - bookedOrders);
    }

    public boolean isFull() {
        return bookedOrders >= capacity;
    }

    public boolean bookSlot() {

        if (bookedOrders >= capacity) {
            return false;
        }

        bookedOrders++;
        return true;
    }

    public boolean cancelBooking() {

        if (bookedOrders <= 0) {
            return false;
        }

        bookedOrders--;
        return true;
    }

    public void displaySlot() {
        System.out.println("Slot ID: " + slotId);
        System.out.println("Date: " + date);
        System.out.println("Time: " + time);
        System.out.println("Capacity: " + capacity);
        System.out.println("Booked Orders: " + bookedOrders);
        System.out.println("Available Capacity: " + getAvailableCapacity());
        System.out.println("Full: " + isFull());
    }
}