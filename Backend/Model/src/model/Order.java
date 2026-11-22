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
    
    public Order(String orderID, Student customer, int capacity){
        this.orderID = orderID;
        this.customer = customer;
        this.itemCount = 0;
        this.status = "Pending";
        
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
}
