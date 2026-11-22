/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package model;

public class User {

    // Attributes
    protected String userID;
    protected String name;
    protected String email;
    protected String password;

    // Constructor
    public User(String userID, String name, String email, String password) {
        this.userID = userID;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    // Getters
    public String getUserID() {
        return userID;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    // Check password
    public boolean checkPassword(String inputPassword) {
        return password.equals(inputPassword);
    }

    // Get user role
    public String getRole() {
        return "User";
    }
}



