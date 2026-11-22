/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;
public class Student extends User{
    
    // Constructor
    public Student(String userID, String name, String email, String password) {
        super(userID, name, email, password);
    }

    // Override getRole()
    @Override
    public String getRole() {
        return "Student";
    }
}
