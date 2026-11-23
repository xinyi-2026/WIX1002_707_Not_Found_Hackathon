/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package model;

public class VendorTest {
    public static void main(String[] args) {

        // Create Vendor
        Vendor vendor = new Vendor(
            "V001",
            "Ali",
            "Ali's Chicken Rice",
            "FSKTM Cafeteria"
        );

        // Display original information
        System.out.println(vendor.getVendorInfo());

        // Update vendor information
        vendor.setStallName("Ali's Best Chicken Rice");
        vendor.setLocation("Ground Floor");

        // Display updated information
        System.out.println("\n===== UPDATED VENDOR =====");
        System.out.println(vendor.getVendorInfo());
    }
}

