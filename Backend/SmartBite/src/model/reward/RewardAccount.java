package model.reward;

public class RewardAccount {

    private String userId;
    private int points;

    public RewardAccount(String userId) {
        this.userId = userId;
        this.points = 0;
    }

    public String getUserId() {
        return userId;
    }

    public int getPoints() {
        return points;
    }

    public void addPoints(int points) {
        if (points > 0) {
            this.points += points;
        }
    }

    public boolean redeemPoints(int points) {
        if (points <= 0 || points > this.points) {
            return false;
        }

        this.points -= points;
        return true;
    }

    public String getMembershipLevel() {

        if (points >= 600) {
            return "Platinum";
        } else if (points >= 300) {
            return "Gold";
        } else if (points >= 100) {
            return "Silver";
        } else {
            return "Bronze";
        }
    }

    public void displayAccount() {
        System.out.println("User ID: " + userId);
        System.out.println("Reward Points: " + points);
        System.out.println("Membership Level: " + getMembershipLevel());
    }
}