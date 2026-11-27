public class UserManager {

    private User[] users;
    private int userCount;

    public UserManager() {
        users = new User[100];
        userCount = 0;
    }

    public boolean registerUser(User user) {

        if (userCount >= users.length) {
            return false;
        }

        if (searchUser(user.getUserID()) != null) {
            return false;
        }

        users[userCount] = user;
        userCount++;

        return true;
    }

    public User searchUser(String userID) {

        for (int i = 0; i < userCount; i++) {

            if (users[i].getUserID().equals(userID)) {
                return users[i];
            }
        }

        return null;
    }

    public boolean login(String userID, String password) {

        User user = searchUser(userID);

        if (user == null) {
            return false;
        }

        return user.getPassword().equals(password);
    }

    public void loadUsers(FileManager fileManager) {
        userCount = fileManager.loadUsers(users);
    }

    public void saveUsers(FileManager fileManager) {
        fileManager.saveUsers(users, userCount);
    }

    public void displayUsers() {

        for (int i = 0; i < userCount; i++) {

            System.out.println("User ID: "+ users[i].getUserID());
            System.out.println("Name: "+ users[i].getName());
            System.out.println("Email: "+ users[i].getEmail());
            System.out.println("----------------");
        }
    }

    public int getUserCount() {
        return userCount;
    }
}