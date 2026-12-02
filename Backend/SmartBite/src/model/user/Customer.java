package model.user;

public class Customer extends User {

    public Customer(String userId, String fullName,
                   String email, String password,
                   String campusId) {

        super(userId, fullName, email, password, campusId);
    }

    @Override
    public String getRole() {
        return "Customer";
    }
}
