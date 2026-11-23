/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

public class InventoryItem {
    private Food food;
    private int stockQuantity;
    private int minimumStock;
    
    public InventoryItem(Food food, int stockQuantity, int minimumStock){
        this.food = food;
        this.stockQuantity = stockQuantity;
        this.minimumStock = minimumStock;
    }
    
    public Food getFood(){
        return food;
    }
    
    public int getStockQuantity(){
        return stockQuantity;
    }
    
    public int getMinimumStock(){
        return minimumStock;
    }
    
    public void setStockQuantity(int stockQuantity){
        this.stockQuantity = stockQuantity;
    }
    
    public boolean isInStock(){
        return stockQuantity > 0;
    }
    
    public boolean reduceStock(int quantity) {
        if (!food.isAvailable() || quantity <= 0 || stockQuantity < quantity) {
            return false;
        }

        stockQuantity -= quantity;
        return true;
    }
    
    public void restock(int quantity){
        if(quantity > 0){
            stockQuantity += quantity;
        }
    }
    public boolean isLowStock(){
        return stockQuantity <= minimumStock;
    }
    
   
}
