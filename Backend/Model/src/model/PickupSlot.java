/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class PickupSlot {
    
    private String slotID;
    private String time;
    private int maxOrders;
    private int currentOrders;
    
    public PickupSlot(String slotID, String time, int maxOrders){
        this.slotID = slotID;
        this.time = time;
        this.maxOrders = maxOrders;
        this.currentOrders = 0;
    }
    
    public String getSlotID(){
        return slotID;
    }
    
    public String getTime(){
        return time;
    }
    
    public int getMaxOrders(){
        return maxOrders;
    }
    
    public int getCurrentOrders(){
        return currentOrders;
    }
    
    public boolean addOrder(){
        if(currentOrders < maxOrders){
            currentOrders++;
            return true;
        } else {
            return false;
        }
    }
}

