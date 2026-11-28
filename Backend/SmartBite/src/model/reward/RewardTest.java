package model.reward;

import model.exceptions.InvalidRewardException;

public class RewardTest {

    public static void main(String[] args) {

        RewardManager manager = new RewardManager(20);

        try {

            System.out.println("===== TEST 1: CREATE REWARD ACCOUNT =====");

            manager.createAccount("U001");

            System.out.println("Reward account created!");
            System.out.println("Total accounts: " + manager.getCount());

            System.out.println("\n===== TEST 2: EARN REWARD POINTS =====");

            manager.earnPoints("U001", 28.30);

            System.out.println("Points earned: "
                    + manager.calculatePoints(28.30));

            System.out.println("Current points: "
                    + manager.getAccount("U001").getPoints());

            System.out.println("\n===== TEST 3: MEMBERSHIP LEVEL =====");

            System.out.println("Membership: "
                    + manager.getAccount("U001").getMembershipLevel());

            System.out.println("\n===== TEST 4: EARN MORE POINTS =====");

            manager.earnPoints("U001", 300);

            System.out.println("Current points: "
                    + manager.getAccount("U001").getPoints());

            System.out.println("Membership: "
                    + manager.getAccount("U001").getMembershipLevel());

            System.out.println("\n===== TEST 5: REDEEM POINTS =====");

            manager.redeemPoints("U001", 100);

            System.out.println("Points redeemed: 100");

            System.out.println("Remaining points: "
                    + manager.getAccount("U001").getPoints());

            System.out.println("\n===== TEST 6: INVALID REDEMPTION =====");

            try {
                manager.redeemPoints("U001", 1000);
            } catch (InvalidRewardException e) {
                System.out.println("Error: " + e.getMessage());
            }

            System.out.println("\n===== TEST 7: DISPLAY ACCOUNTS =====");

            manager.displayAllAccounts();

        } catch (InvalidRewardException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}