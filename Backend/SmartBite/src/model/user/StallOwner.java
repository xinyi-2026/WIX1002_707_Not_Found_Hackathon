package model.user;

public class StallOwner extends User {

    public StallOwner(String userId, String fullName,
                      String email, String password,
                      String campusId) {

        super(userId, fullName, email, password, campusId);
    }

    @Override
    public String getRole() {
        return "owner";
    }
}
