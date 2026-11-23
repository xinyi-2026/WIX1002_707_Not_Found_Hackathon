/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class PickupSlotTest {
    public static void main(String[] args) {

        // Create PickupSlot
        PickupSlot slot1 = new PickupSlot("P001", "12:00 - 12:15", 3);

        // Display PickupSlot details
        System.out.println("Slot ID: " + slot1.getSlotID());
        System.out.println("Time: " + slot1.getTime());
        System.out.println("Maximum Orders: " + slot1.getMaxOrders());

        // Add orders
        System.out.println("\nAdd Order 1: " + slot1.addOrder());
        System.out.println("Add Order 2: " + slot1.addOrder());
        System.out.println("Add Order 3: " + slot1.addOrder());
        System.out.println("Add Order 4: " + slot1.addOrder());

        // Display current orders
        System.out.println("\nCurrent Orders: " + slot1.getCurrentOrders());
    }
}
