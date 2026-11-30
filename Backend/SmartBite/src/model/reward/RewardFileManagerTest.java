
package model.reward;

import model.exceptions.InvalidRewardException;
import java.io.IOException;

public class RewardFileManagerTest {

    public static void main(String[] args) throws IOException{

        RewardManager manager1 = new RewardManager(10);

        try {
            manager1.createAccount("U001");
            manager1.createAccount("U002");

            manager1.earnPoints("U001", 350.00);
            manager1.earnPoints("U002", 80.00);

        } catch (InvalidRewardException e) {
            System.out.println("Error: " + e.getMessage());
        }

        RewardFileManager fileManager =
                new RewardFileManager("rewards.txt");

        System.out.println("===== SAVE REWARDS =====");
        fileManager.saveRewards(manager1);

        RewardManager manager2 = new RewardManager(10);

        System.out.println("\n===== LOAD REWARDS =====");
        fileManager.loadRewards(manager2);

        System.out.println("\n===== LOADED REWARD ACCOUNTS =====");
        manager2.displayAllAccounts();

        System.out.println("\n===== TEST REWARD POINTS =====");

        RewardAccount account = manager2.getAccount("U001");

        if (account != null) {
            System.out.println("U001 Points: " + account.getPoints());
            System.out.println(
                    "U001 Membership: " + account.getMembershipLevel()
            );
        }
    }
}
