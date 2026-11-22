/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class Food {
    
    private String foodID;
    private String foodName;
    private double price;
    private boolean available;
    
    //constuctor
    public Food(String foodID, String foodName, double price, boolean available){
        this.foodID = foodID;
        this.foodName = foodName;
        this.price = price;
        this.available = available;
    }
    
    public String getFoodID(){
        return foodID;
    }
    
    public String getFoodName(){
        return foodName;
    }
    
    public double getPrice(){
        return price;
    }
    
    public boolean isAvailable(){
        return available;
    }
    
    //Setter
    //Update availability
    public void setAvailable(boolean available){
        this.available = available;
    }
}
