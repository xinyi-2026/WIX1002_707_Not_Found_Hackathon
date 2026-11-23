/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Order {
    
    private String orderID;
    private Student customer;
    private OrderItem[] items;
    private int itemCount;
    private String status;
    private PickupSlot pickupSlot;
    
    public Order(String orderID, Student customer, int capacity, PickupSlot pickupSlot){
        this.orderID = orderID;
        this.customer = customer;
        this.itemCount = 0;
        this.status = "Pending";
        this.pickupSlot = pickupSlot;
        
        items = new OrderItem[capacity];
    }
    
    public String getOrderID(){
        return orderID;
    }
    
    public Student getCustomer(){
        return customer;
    }
    
    public String getStatus(){
        return status;
    }
    
    public PickupSlot getPickupSlot(){
        return pickupSlot;
    }
    
    public void setStatus(String status){
        this.status = status;
    }
    
    public boolean addItem(OrderItem item) {
        if (itemCount < items.length) {
            items[itemCount] = item;
            itemCount++;
            return true;
        } else {
            return false;
        }
    }
    
    public double calculateTotal(){
        double total = 0;
        
        for(int i = 0; i < itemCount; i++){
            total += items[i].calculateSubtotal();
        }
        
        return total;
    }
    
    public boolean validateOrder() throws InvalidOrderException{
        if(itemCount == 0){
            throw new InvalidOrderException("Order cannot be empty!");
        }
        for(int i = 0; i < itemCount; i++){
            if(!items[i].getFood().isAvailable()){
                throw new InvalidOrderException("Food is unavailable!");
            }
            
            if(items[i].getQuantity() <= 0){
                throw new InvalidOrderException("Invalid item quantity!");
            }
        }
        return true;
        }
    }

