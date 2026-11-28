package model.reward;

import model.exceptions.InvalidRewardException;

public class RewardManager {

    private RewardAccount[] accounts;
    private int count;

    public RewardManager(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!");
        }

        accounts = new RewardAccount[capacity];
        count = 0;
    }

    public boolean createAccount(String userId)
            throws InvalidRewardException {

        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidRewardException("Invalid user ID!");
        }

        if (getAccount(userId) != null) {
            throw new InvalidRewardException(
                    "Reward account already exists!");
        }

        if (count >= accounts.length) {
            throw new InvalidRewardException(
                    "Reward account list is full!");
        }

        accounts[count] = new RewardAccount(userId.trim());
        count++;

        return true;
    }

    public RewardAccount getAccount(String userId) {

        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }

        userId = userId.trim();

        for (int i = 0; i < count; i++) {

            if (accounts[i].getUserId()
                    .equalsIgnoreCase(userId)) {

                return accounts[i];
            }
        }

        return null;
    }

    public int calculatePoints(double amount) {

        if (amount <= 0
                || Double.isNaN(amount)
                || Double.isInfinite(amount)) {
            return 0;
        }

        if (amount >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }

        return (int) Math.floor(amount);
    }

    public boolean earnPoints(String userId, double amount)
            throws InvalidRewardException {
        
        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidRewardException(
                    "User ID cannot be empty!"
            );
        }
        
        if (amount <= 0 || Double.isNaN(amount)
                || Double.isInfinite(amount)) {
            throw new InvalidRewardException(
                    "Invalid reward amount!"
            );
        }

        RewardAccount account = getAccount(userId);

        if (account == null) {
            throw new InvalidRewardException(
                    "Reward account not found!");
        }

        int earnedPoints = calculatePoints(amount);

        if (account.getPoints() > Integer.MAX_VALUE - earnedPoints) {
            throw new InvalidRewardException(
                    "Reward points exceed the maximum limit!"
            );
        }

        account.addPoints(earnedPoints);

        return true;
    }

    public boolean redeemPoints(String userId, int points)
            throws InvalidRewardException {
        
        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidRewardException(
                    "User ID cannot be empty!"
            );
        }

        RewardAccount account = getAccount(userId);

        if (account == null) {
            throw new InvalidRewardException(
                    "Reward account not found!");
        }

        if (!account.redeemPoints(points)) {
            throw new InvalidRewardException(
                    "Insufficient points or invalid amount!");
        }

        return true;
    }

    public int getCount() {
        return count;
    }
    
    // Get reward account by index
    public RewardAccount getAccount(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return accounts[index];
    }

    // Add a reward account loaded from a file
    public boolean addLoadedAccount(String userId, int points)
            throws InvalidRewardException {

        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidRewardException("Invalid user ID!");
        }

        if (points < 0) {
            throw new InvalidRewardException("Invalid reward points!");
        }

        if (getAccount(userId) != null) {
            throw new InvalidRewardException(
                    "Reward account already exists!"
            );
        }

        if (count >= accounts.length) {
            throw new InvalidRewardException(
                    "Reward account list is full!"
            );
        }

        RewardAccount account = new RewardAccount(userId);
        account.addPoints(points);

        accounts[count] = account;
        count++;

        return true;
    }

    public void displayAllAccounts() {

        System.out.println("===== REWARD ACCOUNTS =====");

        for (int i = 0; i < count; i++) {
            accounts[i].displayAccount();
            System.out.println("-------------------------");
        }
    }
}