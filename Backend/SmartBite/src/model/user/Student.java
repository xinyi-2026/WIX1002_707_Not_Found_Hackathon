package model.user;

public class Student extends User {

    public Student(String userId, String fullName,
                   String email, String password,
                   String campusId) {

        super(userId, fullName, email, password, campusId);
    }

    @Override
    public String getRole() {
        return "Student";
    }
}
