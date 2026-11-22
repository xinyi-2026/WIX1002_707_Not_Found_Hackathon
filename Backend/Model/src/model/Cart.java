/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Cart {
    
    private OrderItem[] items;
    private int itemCount;
    
    public Cart(int capacity){
        this.itemCount = 0;
        items = new OrderItem[capacity];
    }
    
    public boolean addItem(OrderItem item){
        if(itemCount < items.length){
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
    
    public boolean removeItem(int index){
        if(index < 0 || index >= itemCount){
            return false;
        }
        
        for(int i = index; i < itemCount - 1; i++){
            items[i] = items[i+1];
        }
        
        items[itemCount - 1] = null;
        itemCount--;
        
        return true;
    }
}
