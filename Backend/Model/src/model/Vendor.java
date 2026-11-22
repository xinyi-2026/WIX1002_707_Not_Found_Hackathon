/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Vendor {
    
    private String vendorID;
    private String vendorName;
    private String stallName;
    private String location;
    
    public Vendor(String vendorID, String vendorName, String stallName, String location){
        this.vendorID = vendorID;
        this.vendorName = vendorName;
        this.stallName = stallName;
        this.location = location;
    }
    
    public String getVendorID(){
        return vendorID;
    }
    
    public String getVendorName(){
        return vendorName;
    }
    
    public String getStallName(){
        return stallName;
    }
    
    public String getLocation(){
        return location;
    }
    
    public void setVendorName(String vendorName){
        this.vendorName = vendorName;
    }
    
    public void setStallName(String stallName){
        this.stallName = stallName;
    }
    
    public void setLocation(String location){
        this.location = location;
    }
    
    public String getVendorInfo(){
    return "Vendor ID: " + getVendorID()
            + "\nVendor Name: " + getVendorName()
            + "\nStall Name: " + getStallName()
            + "\nLocation: " + getLocation();
}
}
