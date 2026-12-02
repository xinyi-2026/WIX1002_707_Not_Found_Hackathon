
package model.user;

import java.io.IOException;
import model.exceptions.InvalidUserException;
import model.exceptions.DuplicateUserException;

public class UserFileManagerTest {

    public static void main(String[] args) {

        try {

            // Step 1: Create original user manager
            UserManager userManager = new UserManager(10);

            userManager.registerUser(
                    new Customer(
                            "U001",
                            "Alex Tan",
                            "alex@gmail.com",
                            "12345",
                            "ST001"
                    )
            );

            userManager.registerUser(
                    new StallOwner(
                            "U002",
                            "John Lim",
                            "john@gmail.com",
                            "67890",
                            "ST002"
                    )
            );

            // Step 2: Save users
            UserFileManager fileManager =
                    new UserFileManager("users.txt");

            System.out.println("===== SAVE USERS =====");

            fileManager.saveUsers(userManager);

            // Step 3: Create a new empty manager
            UserManager newUserManager = new UserManager(10);

            // Step 4: Load users from file
            System.out.println("\n===== LOAD USERS =====");

            fileManager.loadUsers(newUserManager);

            System.out.println(
                    "Total loaded users: " + newUserManager.getCount()
            );

            // Step 5: Test student login
            System.out.println("\n===== TEST STUDENT LOGIN =====");

            User student = newUserManager.login(
                    "alex@gmail.com", "12345"
            );

            System.out.println("Login successful!");
            System.out.println("Name: " + student.getFullName());
            System.out.println("Role: " + student.getRole());

            // Step 6: Test staff login
            System.out.println("\n===== TEST STAFF LOGIN =====");

            User staff = newUserManager.login(
                    "john@gmail.com", "67890"
            );

            System.out.println("Login successful!");
            System.out.println("Name: " + staff.getFullName());
            System.out.println("Role: " + staff.getRole());

        } catch (IOException |
                 InvalidUserException |
                 DuplicateUserException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
