
package model.user;

public abstract class User {

    private String userId;
    private String fullName;
    private String email;
    private String password;
    private String campusId;

    public User(String userId, String fullName,
                String email, String password,
                String campusId) {

        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.campusId = campusId;
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getCampusId() {
        return campusId;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }

    public boolean checkPassword(String password) {
        return this.password.equals(password);
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setCampusId(String campusId) {
        this.campusId = campusId;
    }

    public abstract String getRole();
    
}
