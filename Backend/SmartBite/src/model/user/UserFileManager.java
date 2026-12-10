
package model.user;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;
import model.storage.SupabaseStorage;

public class UserFileManager {

    private String fileName;

    public UserFileManager(String fileName) {
        this.fileName = fileName;
    }

    // Save all users to a text file
    public void saveUsers(UserManager userManager)
            throws IOException {

        FileWriter writer = new FileWriter(fileName);

        for (int i = 0; i < userManager.getCount(); i++) {

            User user = userManager.getUser(i);

            if (user != null) {

                writer.write(
                        user.getRole() + "|" +
                        user.getUserId() + "|" +
                        user.getFullName() + "|" +
                        user.getEmail() + "|" +
                        user.getPassword() + "|" +
                        user.getCampusId()
                );

                writer.write(System.lineSeparator());
            }
        }

        writer.close();
        SupabaseStorage.uploadFile(fileName);

        System.out.println("Users saved successfully!");
    }

    // Load users from a text file
    public void loadUsers(UserManager userManager)
            throws IOException {

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println("User file not found. Starting empty.");
            return;
        }

        Scanner scanner = new Scanner(file);

        while (scanner.hasNextLine()) {

            String line = scanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 6) {
                System.out.println("Invalid user record skipped.");
                continue;
            }

            User user = null;

            if (data[0].equalsIgnoreCase("customer")) {
                user = new Customer(
                        data[1], data[2], data[3],
                        data[4], data[5]
                );
            } else if (data[0].equalsIgnoreCase("owner")) {
                user = new StallOwner(
                        data[1], data[2], data[3],
                        data[4], data[5]
                );
            }

            if (user != null) {
                try {
                    userManager.addLoadedUser(user);
                } catch (Exception e) {
                    System.out.println(
                            "User record skipped: " + e.getMessage()
                    );
                }
            }
        }

        scanner.close();

        System.out.println("Users loaded successfully!");
    }
}
