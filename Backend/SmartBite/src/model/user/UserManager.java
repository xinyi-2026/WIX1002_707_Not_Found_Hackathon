
package model.user;

import model.exceptions.InvalidUserException;
import model.exceptions.DuplicateUserException;

public class UserManager {

    private User[] users;
    private int count;

    public UserManager(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero!"
            );
        }

        users = new User[capacity];
        count = 0;
    }

    // Register a new user
    public boolean registerUser(User user)
            throws InvalidUserException, DuplicateUserException {

        validateUser(user);

        users[count] = user;
        count++;

        return true;
    }

    // Validate user information
    private void validateUser(User user)
            throws InvalidUserException, DuplicateUserException {

        if (user == null) {
            throw new InvalidUserException("User cannot be null!");
        }

        if (user.getUserId() == null ||
            user.getUserId().trim().isEmpty() ||
            user.getFullName() == null ||
            user.getFullName().trim().isEmpty() ||
            user.getEmail() == null ||
            user.getEmail().trim().isEmpty() ||
            user.getCampusId() == null ||
            user.getCampusId().trim().isEmpty()) {

            throw new InvalidUserException(
                    "Required user information is missing!"
            );
        }

        if (!user.getEmail().contains("@")) {
            throw new InvalidUserException("Invalid email address!");
        }

        if (user.getPassword() == null ||
            user.getPassword().trim().isEmpty()) {

            throw new InvalidUserException("Invalid password!");
        }

        if (count >= users.length) {
            throw new InvalidUserException("User storage is full!");
        }

        for (int i = 0; i < count; i++) {

            if (users[i].getUserId().equalsIgnoreCase(user.getUserId())) {
                throw new DuplicateUserException(
                        "User ID already exists!"
                );
            }

            if (users[i].getEmail().equalsIgnoreCase(user.getEmail())) {
                throw new DuplicateUserException(
                        "Email already registered!"
                );
            }
            
            if (users[i].getCampusId().equalsIgnoreCase(
                    user.getCampusId())) {

                throw new DuplicateUserException(
                        "Campus ID already registered!"
                );
            }
        }
    }

    // Add a user loaded from a file
    public boolean addLoadedUser(User user)
            throws InvalidUserException, DuplicateUserException {

        validateUser(user);

        users[count] = user;
        count++;

        return true;
    }

    // Login
    public User login(String email, String password)
            throws InvalidUserException {

        if (email == null || password == null ||
            email.trim().isEmpty() || password.isEmpty()) {

            throw new InvalidUserException(
                    "Email and password are required!"
            );
        }

        for (int i = 0; i < count; i++) {

            if (users[i].getEmail().equalsIgnoreCase(email) &&
                users[i].checkPassword(password)) {

                return users[i];
            }
        }

        throw new InvalidUserException(
                "Incorrect email or password!"
        );
    }

    public int getCount() {
        return count;
    }

    // Get user by array position
    public User getUser(int index) {

        if (index < 0 || index >= count) {
            return null;
        }

        return users[index];
    }

    // Get user by email
    public User getUserByEmail(String email) {

        if (email == null) {
            return null;
        }

        for (int i = 0; i < count; i++) {

            if (users[i].getEmail().equalsIgnoreCase(email)) {
                return users[i];
            }
        }

        return null;
    }
    
    // Get user by ID
    public User getUserById(String userId) {

        if (userId == null) {
            return null;
        }

        for (int i = 0; i < count; i++) {

            if (users[i].getUserId().equalsIgnoreCase(userId)) {
                return users[i];
            }
        }

        return null;
    }
    
    // Get user by campus ID
    public User getUserByCampusId(String campusId) {

        if (campusId == null) {
            return null;
        }

        for (int i = 0; i < count; i++) {
            if (users[i].getCampusId().equalsIgnoreCase(campusId)) {
                return users[i];
            }
        }

        return null;
    }
}
