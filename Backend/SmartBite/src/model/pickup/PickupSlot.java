package model.pickup;

public class PickupSlot {

    private String slotId;
    private String date;
    private String time;
    private int capacity;
    private int bookedOrders;

    public PickupSlot(String slotId, String date, String time, int capacity) {
        this.slotId = slotId;
        this.date = date;
        this.time = time;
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

    public int getBookedOrders() {
        return bookedOrders;
    }

    public int getAvailableCapacity() {
        return capacity - bookedOrders;
    }

    public boolean isFull() {
        return bookedOrders >= capacity;
    }

    public boolean bookSlot() {
        if (isFull()) {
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