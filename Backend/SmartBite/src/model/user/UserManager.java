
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
    
    // Update an existing user's profile
    public boolean updateUserProfile(
            String userId,
            String fullName,
            String email,
            String campusId)
            throws InvalidUserException, DuplicateUserException {

        User user = getUserById(userId);

        if (user == null) {
            throw new InvalidUserException("User not found!");
        }

        if (fullName == null || fullName.trim().isEmpty()
                || email == null || email.trim().isEmpty()
                || campusId == null || campusId.trim().isEmpty()) {

            throw new InvalidUserException(
                    "All profile fields are required!");
        }

        String cleanName = fullName.trim();
        String cleanEmail = email.trim();
        String cleanCampusId = campusId.trim();

        if (!cleanEmail.contains("@")) {
            throw new InvalidUserException(
                    "Invalid email address!");
        }

        // Check whether another user already uses these details
        for (int i = 0; i < count; i++) {

            User existing = users[i];

            if (existing == user) {
                continue;
            }

            if (existing.getEmail().equalsIgnoreCase(cleanEmail)) {
                throw new DuplicateUserException(
                        "Email already registered!");
            }

            if (existing.getCampusId().equalsIgnoreCase(cleanCampusId)) {
                throw new DuplicateUserException(
                        "Campus ID already registered!");
            }
        }

        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        user.setCampusId(cleanCampusId);

        return true;
    }
    
    // Change an existing user's password
    public boolean changePassword(
            String email,
            String role,
            String currentPassword,
            String newPassword)
            throws InvalidUserException {

        if (email == null || email.trim().isEmpty()
                || currentPassword == null || currentPassword.isEmpty()
                || newPassword == null || newPassword.isEmpty()) {

            throw new InvalidUserException(
                    "Please complete all password fields.");
        }

        User user = getUserByEmail(email.trim());

        if (user == null || !user.checkPassword(currentPassword)) {
            throw new InvalidUserException(
                    "Incorrect email or current password.");
        }

        boolean isCustomer = user instanceof Customer;

        if (("customer".equalsIgnoreCase(role) && !isCustomer)
                || ("owner".equalsIgnoreCase(role) && isCustomer)
                || (!"customer".equalsIgnoreCase(role)
                    && !"owner".equalsIgnoreCase(role))) {

            throw new InvalidUserException(
                    "The selected account type is incorrect.");
        }

        if (newPassword.length() < 9) {
            throw new InvalidUserException(
                    "Password must contain at least 9 characters.");
        }

        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (int i = 0; i < newPassword.length(); i++) {
            char c = newPassword.charAt(i);

            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }

        if (!hasLetter || !hasDigit || !hasSpecial) {
            throw new InvalidUserException(
                    "Password needs a letter, a digit and a special character.");
        }

        if (currentPassword.equals(newPassword)) {
            throw new InvalidUserException(
                    "Your new password must be different.");
        }

        user.setPassword(newPassword);

        return true;
    }
    
    
    public boolean resetPassword(
            String email,
            String campusId,
            String role,
            String newPassword)
            throws InvalidUserException {

        if (email == null || email.trim().isEmpty()
                || campusId == null || campusId.trim().isEmpty()
                || newPassword == null || newPassword.isEmpty()) {
            throw new InvalidUserException("Please complete all fields.");
        }

        User user = getUserByEmail(email.trim());

        if (user == null
                || !user.getCampusId().equalsIgnoreCase(campusId.trim())) {
            throw new InvalidUserException(
                    "Email or Campus ID is incorrect.");
        }

        boolean isCustomer = user instanceof Customer;
        boolean isOwner = user instanceof StallOwner;

        if (("customer".equalsIgnoreCase(role) && !isCustomer)
                || ("owner".equalsIgnoreCase(role) && !isOwner)
                || (!"customer".equalsIgnoreCase(role)
                    && !"owner".equalsIgnoreCase(role))) {

            throw new InvalidUserException(
                    "The selected account type is incorrect.");
        }

        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (int i = 0; i < newPassword.length(); i++) {
            char c = newPassword.charAt(i);

            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }

        if (newPassword.length() < 9
                || !hasLetter || !hasDigit || !hasSpecial) {
            throw new InvalidUserException(
                    "Password needs at least 9 characters, "
                    + "a letter, a digit and a special character.");
        }

        user.setPassword(newPassword);

        return true;
    }

}
