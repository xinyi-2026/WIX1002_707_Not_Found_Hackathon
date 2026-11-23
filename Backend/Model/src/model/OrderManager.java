/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class OrderManager {
    private Order[] orders;
    private int orderCount;
    
    public OrderManager(int capacity){
        this.orderCount = 0;
        orders = new Order[capacity];
    }
    
    public int getOrderCount(){
        return orderCount;
    }
    
    public boolean addOrder(Order order){
        
        if(findOrder(order.getOrderID()) != null){
            return false;
        }
        
        if(orderCount < orders.length){
            orders[orderCount] = order;
            orderCount++;
            return true;
        } else {
             return false;
        }  
    }
    
    public Order findOrder(String orderID){
        for(int i = 0; i< orderCount; i++){
            if(orders[i].getOrderID().equals(orderID)){
                return orders[i];
            }
        }
        return null;
    }
    
    public boolean updateOrderStatus(String orderID, String status){

        Order order = findOrder(orderID);

        if(order == null){
            return false;
        }

        order.setStatus(status);

        return true;
    }
    
    public boolean removeOrder(String orderID){
        if(orderID == null){
            return false;
        }
        
        int index = -1;
        
        for(int i = 0; i < orderCount; i++){
            if(orders[i].getOrderID().equals(orderID)){
                index = i;
                break;
            }
        }
        
        if(index == -1){
            return false;
        }
        
        for(int i = index; i < orderCount - 1; i++){
            orders[i]  =orders[i + 1];
        }
        
        orders[orderCount - 1] = null;
        orderCount--;
        
        return true;
    }
    
    public boolean placeOrder(Order order) throws InvalidOrderException{
        order.validateOrder();
        
        if(findOrder(order.getOrderID()) != null){
            return false;
        }
        
        if(orderCount >= orders.length){
            return false;
        }
        
        if(!order.getPickupSlot().addOrder()){
            return false;
        }
        
        orders[orderCount] = order;
        orderCount++;
        
        return true;
    }
}
