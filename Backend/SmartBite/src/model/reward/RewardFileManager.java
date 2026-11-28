
package model.reward;

import model.exceptions.InvalidRewardException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class RewardFileManager {

    private String fileName;

    public RewardFileManager(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "File name cannot be empty!"
            );
        }

        this.fileName = fileName.trim();
    }

    // Save reward accounts
    public void saveRewards(RewardManager rewardManager) {

        if (rewardManager == null) {
            throw new IllegalArgumentException(
                    "Reward manager cannot be null!"
            );
        }

        try (FileWriter writer = new FileWriter(fileName)) {

            for (int i = 0; i < rewardManager.getCount(); i++) {

                RewardAccount account = rewardManager.getAccount(i);

                writer.write(
                        account.getUserId() + "|"
                        + account.getPoints() + "\n"
                );
            }

            System.out.println("Rewards saved successfully!");

        } catch (IOException e) {
            System.out.println(
                    "Error saving rewards: " + e.getMessage()
            );
        }
    }

    // Load reward accounts
    public void loadRewards(RewardManager rewardManager) {
        
        if (rewardManager == null) {
            throw new IllegalArgumentException(
                    "Reward manager cannot be null!"
            );
        }

        File file = new File(fileName);

        if (!file.exists()) {
            System.out.println("Reward file does not exist yet!");
            return;
        }

        try (Scanner scanner = new Scanner(file)) {

            while (scanner.hasNextLine()) {

                String line = scanner.nextLine();
                
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                String[] data = line.split("\\|", -1);

                if (data.length != 2) {
                    continue;
                }

                try {
                    String userId = data[0];
                    int points = Integer.parseInt(data[1].trim());

                    if (userId.trim().isEmpty() || points < 0) {
                        continue;
                    }

                    rewardManager.addLoadedAccount(userId, points);

                } catch (InvalidRewardException |
                        NumberFormatException e) {
                    // Skip invalid or duplicate records
                }
            }


            System.out.println("Rewards loaded successfully!");

        } catch (IOException e) {
            System.out.println("Error loading rewards: " + e.getMessage());
        }
    }
}
