/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;
public class UserManager {
    private User[] users;
    private int userCount;
    
    public UserManager(int capacity){
        this.userCount = 0;
        users = new User[capacity];
    }
    
    public int getUserCount(){
        return userCount;
    }
    
    public boolean addUser(User user){
        if(findUser(user.getUserID()) != null){
            return false;
        }
        if(userCount < users.length){
            users[userCount] = user;
            userCount++;
            return true;
        } else {
            return false;
        }
    }
    
    public User findUser(String userID){
        for(int i = 0; i < userCount; i++){
            if(users[i].getUserID().equals(userID)){
                return users[i];
            }
        }
        
        return null;
    }
    
    public User login(String userID, String password)throws InvalidLoginException{
        User user = findUser(userID);

        if(user == null){
            throw new InvalidLoginException("User not found!");
        }
        
        if(!user.checkPassword(password)){
            throw new InvalidLoginException("Incorrect password!");
        }
        
        return user;
    }
}
