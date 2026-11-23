/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;
public class FoodManager {
    private Food[] foods;
    private int foodCount;
    
    public FoodManager(int capacity){
        this.foodCount = 0;
        foods = new Food[capacity];
    }
    
    public int getFoodCount(){
        return foodCount;
    }
    
    public Food findFood(String foodID){
        for(int i = 0; i < foodCount; i++){
            if(foods[i].getFoodID().equals(foodID)){
                return foods[i];
            }
        }
        return null;
    }
    
    public boolean addFood(Food food){
        if(findFood(food.getFoodID()) != null){
            return false;
        }
        if(foodCount < foods.length){
            foods[foodCount] = food;
            foodCount++;
            return true;
        } else {
            return false;
        }
    }
    
    public boolean removeFood(String foodID){
        if(foodID == null){
            return false;
        }
        
        int index = -1;

        for(int i = 0; i < foodCount; i++){
            if(foods[i].getFoodID().equals(foodID)){
                index = i;
                break;
            }
        }
        
        if(index == -1){
            return false;
        }
        
        for(int i = index; i < foodCount - 1; i++){
            foods[i] = foods[i + 1];
        }
        
        foods[foodCount - 1] = null;
        foodCount--;
        
        return true;
    }
}
