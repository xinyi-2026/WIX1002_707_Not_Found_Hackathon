/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class OrderItem {
    
    private Food food;
    private int quantity;
    
    public OrderItem(Food food, int quantity){
        this.food = food;
        this.quantity = quantity;
    }
    
    public Food getFood(){
        return food;
    }
    
    public int getQuantity(){
        return quantity;
    }
    
    //update quantity
    public void setQuantity(int quantity){
        this.quantity = quantity;
    }
    
    public double calculateSubtotal(){
        return food.getPrice() * quantity;
    }
}
