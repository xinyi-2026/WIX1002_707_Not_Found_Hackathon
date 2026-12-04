
package model.api;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import model.food.FoodManager;
import model.food.Food;
import model.food.FoodFileManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import model.exceptions.InvalidFoodException;
import model.exceptions.DuplicateFoodException;
import model.inventory.*;
import model.order.*;
import model.pickup.*;
import model.exceptions.InvalidPickupException;
import model.exceptions.InvalidIngredientException;
import model.exceptions.InsufficientStockException;
import model.exceptions.InvalidCartException;
import model.exceptions.InvalidOrderException;
import model.exceptions.InvalidRewardException;
import model.user.UserManager;
import model.user.User;
import model.user.UserFileManager;
import model.user.Customer;
import model.user.StallOwner;
import model.reward.RewardManager;
import model.reward.RewardAccount;
import model.reward.RewardFileManager;
import model.ai.AiHelper;
import model.discount.Discount;
import model.discount.DiscountManager;
import model.discount.DiscountFileManager;



public class ApiServer {
    
    private UserManager userManager;
    private UserFileManager userFileManager;

    private HttpServer server;
    private FoodManager foodManager;
    private FoodFileManager foodFileManager;
    
    private IngredientManager ingredientManager;
    private FoodIngredientManager foodIngredientManager;
    private IngredientFileManager ingredientFileManager;
    private FoodIngredientFileManager relationshipFileManager;
    
    private OrderManager orderManager;
    private OrderFileManager orderFileManager;

    private PickupManager pickupManager;
    private PickupFileManager pickupFileManager;
    private RewardManager rewardManager;
    private RewardFileManager rewardFileManager;
    private DiscountManager discountManager;
    private DiscountFileManager discountFileManager;

    public ApiServer(int port,
                 UserManager userManager,
                 FoodManager foodManager,
                 IngredientManager ingredientManager,
                 FoodIngredientManager foodIngredientManager,
                 OrderManager orderManager,
                 OrderFileManager orderFileManager,
                 PickupManager pickupManager,
                 PickupFileManager pickupFileManager,
                 RewardManager rewardManager,
                 RewardFileManager rewardFileManager,
                 DiscountManager discountManager,
                 DiscountFileManager discountFileManager)
        throws IOException {
        
            this.userManager = userManager;
            this.userFileManager = new UserFileManager("users.txt");

            this.foodManager = foodManager;
            this.foodFileManager = new FoodFileManager("foods.txt");

            this.ingredientManager = ingredientManager;
            this.foodIngredientManager = foodIngredientManager;

            this.ingredientFileManager =
                    new IngredientFileManager("ingredients.txt");

            this.relationshipFileManager =
                    new FoodIngredientFileManager("food_ingredients.txt");

            this.orderManager = orderManager;
            this.orderFileManager = orderFileManager;

            this.pickupManager = pickupManager;
            this.pickupFileManager = pickupFileManager;
            this.rewardManager = rewardManager;
            this.rewardFileManager = rewardFileManager;
            this.discountManager = discountManager;
            this.discountFileManager = discountFileManager;

            server = HttpServer.create(
                    new InetSocketAddress("0.0.0.0", port), 0);
            
        server.createContext("/api/register", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                StringBuilder body = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                String json = body.toString();

                String fullName = extractJsonValue(json, "fullName");
                String email = extractJsonValue(json, "email");
                String password = extractJsonValue(json, "password");
                String campusId = extractJsonValue(json, "campusId");
                String role = extractJsonValue(json, "role");

                if (fullName.trim().isEmpty()
                        || email.trim().isEmpty()
                        || password.isEmpty()
                        || campusId.trim().isEmpty()) {
                    throw new IllegalArgumentException(
                            "All fields are required.");
                }

                if (!"customer".equalsIgnoreCase(role)
                        && !"owner".equalsIgnoreCase(role)) {
                    throw new IllegalArgumentException(
                            "Invalid account role.");
                }

                synchronized (userManager) {

                    if (userManager.getUserByEmail(email) != null) {
                        sendResponse(exchange, 409,
                                "{\"error\":\"Email already registered.\"}");
                        return;
                    }

                    if (userManager.getUserByCampusId(campusId) != null) {
                        sendResponse(exchange, 409,
                                "{\"error\":\"Campus ID already registered.\"}");
                        return;
                    }

                    int nextNumber = 1;

                    for (int i = 0; i < userManager.getCount(); i++) {
                        String existingId =
                                userManager.getUser(i).getUserId();

                        if (existingId.matches("U\\d+")) {
                            int number = Integer.parseInt(
                                    existingId.substring(1));
                            nextNumber = Math.max(nextNumber, number + 1);
                        }
                    }

                    String userId = String.format("U%03d", nextNumber);

                    User newUser;

                    if ("customer".equalsIgnoreCase(role)) {
                        newUser = new Customer(
                                userId, fullName, email,
                                password, campusId);
                    } else {
                        newUser = new StallOwner(
                                userId, fullName, email,
                                password, campusId);
                    }

                    userManager.registerUser(newUser);

                    // Automatically create reward account for customers
                    if (newUser instanceof Customer) {
                        rewardManager.createAccount(userId);
                        rewardFileManager.saveRewards(rewardManager);
                    }

                    userFileManager.saveUsers(userManager);

                    sendResponse(exchange, 201,
                            "{\"success\":true,"
                            + "\"userId\":\"" + userId + "\","
                            + "\"message\":\"Account registered successfully\"}");
                }

            } catch (Exception e) {
                e.printStackTrace();

                sendResponse(exchange, 400,
                        "{\"error\":\"Registration failed. Check your information.\"}");
            }
        });
        
        server.createContext("/api/login", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                StringBuilder body = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                String json = body.toString();

                String email = extractJsonValue(json, "email");
                String password = extractJsonValue(json, "password");
                String role = extractJsonValue(json, "role");
                
                if (!role.equalsIgnoreCase("customer")
                        && !role.equalsIgnoreCase("owner")) {
                    sendResponse(exchange, 400,
                            "{\"success\":false,\"message\":\"Invalid role.\"}");
                    return;
                }

                synchronized (userManager) {

                    User user = userManager.login(email, password);

                    boolean isCustomer =
                            user instanceof Customer;

                    if (("customer".equalsIgnoreCase(role) && !isCustomer)
                            || ("owner".equalsIgnoreCase(role) && isCustomer)) {
                        sendResponse(exchange, 401,
                                "{\"error\":\"Incorrect account role.\"}");
                        return;
                    }

                    sendResponse(exchange, 200,
                            "{\"success\":true,"
                            + "\"userId\":\"" + user.getUserId() + "\","
                            + "\"fullName\":\"" + user.getFullName() + "\","
                            + "\"email\":\"" + user.getEmail() + "\","
                            + "\"campusId\":\"" + user.getCampusId() + "\","
                            + "\"role\":\""
                            + (isCustomer ? "customer" : "owner") + "\"}");
                }

            } catch (Exception e) {
                sendResponse(exchange, 401,
                        "{\"error\":\"Incorrect email or password.\"}");
            }
        });
        
        // Change Student or Staff Password
        server.createContext("/api/change-password", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                StringBuilder body = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                String json = body.toString();

                String email = extractJsonValue(json, "email");
                String role = extractJsonValue(json, "role");
                String currentPassword =
                        extractJsonValue(json, "currentPassword");
                String newPassword =
                        extractJsonValue(json, "newPassword");

                synchronized (userManager) {

                    userManager.changePassword(
                            email,
                            role,
                            currentPassword,
                            newPassword
                    );

                    // Save the new password to users.txt
                    userFileManager.saveUsers(userManager);
                }

                sendResponse(exchange, 200,
                        "{\"success\":true,"
                        + "\"message\":\"Password changed successfully.\"}");

            } catch (Exception e) {

                String message = e.getMessage();

                if (message == null) {
                    message = "Unable to change password.";
                }

                sendResponse(exchange, 400,
                        "{\"success\":false,"
                        + "\"error\":\"" + jsonEscape(message) + "\"}");
            }
        });
        
        
        server.createContext("/api/reset-password", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                StringBuilder body = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                String json = body.toString();

                String email = extractJsonValue(json, "email");
                String campusId = extractJsonValue(json, "campusId");
                String role = extractJsonValue(json, "role");
                String newPassword = extractJsonValue(json, "newPassword");

                synchronized (userManager) {
                    userManager.resetPassword(
                            email, campusId, role, newPassword);

                    userFileManager.saveUsers(userManager);
                }

                sendResponse(exchange, 200,
                        "{\"success\":true,"
                        + "\"message\":\"Password reset successfully.\"}");

            } catch (Exception e) {
                sendResponse(exchange, 400,
                        "{\"error\":\"Email, Campus ID or account details are incorrect, or the new password is invalid.\"}");
            }
        });


        server.createContext("/api/foods", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods",
                    "GET, POST, PUT, DELETE, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers",
                    "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                handleAddFood(exchange);
                return;
            }
            
            if (exchange.getRequestMethod().equals("PUT")) {
                handleUpdateFood(exchange);
                return;
            }
            
            if (exchange.getRequestMethod().equals("DELETE")) {
                handleDeleteFood(exchange);
                return;
            }

            if (!exchange.getRequestMethod().equals("GET")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder json = new StringBuilder();

            json.append("[");

            for (int i = 0; i < foodManager.getCount(); i++) {

                Food food = foodManager.getFood(i);
                refreshFoodStockAvailability(food);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{");
                json.append("\"foodId\":\"").append(food.getFoodId()).append("\",");
                json.append("\"name\":\"").append(food.getName()).append("\",");
                json.append("\"description\":\"").append(food.getDescription()).append("\",");
                json.append("\"category\":\"").append(food.getCategory()).append("\",");
                json.append("\"price\":").append(food.getPrice()).append(",");
                json.append("\"available\":").append(food.isAvailable()).append(",");
                json.append("\"manualAvailable\":").append(food.isManualAvailable()).append(",");
                json.append("\"stockAvailable\":").append(food.isStockAvailable());
                json.append("}");
            }

            json.append("]");

            sendResponse(exchange, 200, json.toString());
        });
        
            server.createContext("/api/ingredients", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods",
                    "GET, POST, PUT, DELETE, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers",
                    "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                handleAddIngredient(exchange);
                return;
            }

            if (exchange.getRequestMethod().equals("PUT")) {
                handleUpdateIngredient(exchange);
                return;
            }
            
            if (exchange.getRequestMethod().equals("DELETE")) {
                handleDeleteIngredient(exchange);
                return;
            }

            if (!exchange.getRequestMethod().equals("GET")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < ingredientManager.getCount(); i++) {

                Ingredient ingredient =
                        ingredientManager.getIngredient(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{");
                json.append("\"ingredientId\":\"")
                        .append(ingredient.getIngredientId()).append("\",");
                json.append("\"name\":\"")
                        .append(ingredient.getName()).append("\",");
                json.append("\"quantity\":")
                        .append(ingredient.getQuantity()).append(",");
                json.append("\"unit\":\"")
                        .append(ingredient.getUnit()).append("\",");
                json.append("\"reorderLevel\":")
                        .append(ingredient.getReorderLevel());
                json.append("}");
            }

            json.append("]");

            sendResponse(exchange, 200, json.toString());
        });
            
            
            
        server.createContext("/api/food-ingredients", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods",
                    "GET, POST, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers",
                    "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            
            if (exchange.getRequestMethod().equals("GET")) {
                handleGetFoodIngredients(exchange);
                return;
            }

            if (exchange.getRequestMethod().equals("POST")) {
                handleAddFoodIngredient(exchange);
                return;
            }

            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
        });
        
        
        // Cancel an order, restore ingredients and refund rewards.
        server.createContext("/api/orders/cancel", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"success\":false,\"message\":\"Method not allowed\"}");
                return;
            }

            StringBuilder body = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            exchange.getRequestBody(),
                            StandardCharsets.UTF_8))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            try {

                String orderId = extractJsonValue(
                        body.toString(), "orderId");

                String requesterId = extractJsonValue(
                        body.toString(), "requesterId");

                if (orderId == null || orderId.trim().isEmpty()
                        || requesterId == null
                        || requesterId.trim().isEmpty()) {

                    sendResponse(exchange, 400,
                            "{\"success\":false,\"message\":\"Order ID and requester ID are required\"}");
                    return;
                }

                synchronized (pickupManager) {

                    Order order = orderManager.getOrder(orderId);

                    if (order == null) {
                        sendResponse(exchange, 404,
                                "{\"success\":false,\"message\":\"Order not found\"}");
                        return;
                    }

                    // Verify that the requester is a registered user.
                    User requester =
                            userManager.getUserById(requesterId);

                    if (requester == null) {
                        sendResponse(exchange, 403,
                                "{\"success\":false,\"message\":\"Requester not found\"}");
                        return;
                    }

                    // Students can only cancel their own orders.
                    if (requester instanceof Customer) {

                        if (!order.getUserId().equalsIgnoreCase(
                                requester.getUserId())) {

                            sendResponse(exchange, 403,
                                    "{\"success\":false,\"message\":\"You cannot cancel another customer's order\"}");
                            return;
                        }

                    } else if (!(requester instanceof StallOwner)) {

                        sendResponse(exchange, 403,
                                "{\"success\":false,\"message\":\"Not authorized to cancel this order\"}");
                        return;
                    }

                    // Prevent restoring stock or rewards twice.
                    if ("Cancelled".equalsIgnoreCase(order.getStatus())) {
                        sendResponse(exchange, 200,
                                "{\"success\":true,\"alreadyCancelled\":true}");
                        return;
                    }

                    // Only Pending orders can be cancelled.
                    if (!"Pending".equalsIgnoreCase(order.getStatus())) {
                        sendResponse(exchange, 409,
                                "{\"success\":false,\"message\":\"Only pending orders can be cancelled\"}");
                        return;
                    }

                    // Read the original reward transaction.
                    int redeemedPoints = order.getRedeemedPoints();
                    int earnedPoints = order.getEarnedPoints();

                    RewardAccount account =
                            rewardManager.getAccount(order.getUserId());

                    if ((redeemedPoints > 0 || earnedPoints > 0)
                            && account == null) {

                        sendResponse(exchange, 409,
                                "{\"success\":false,\"message\":\"Reward account not found. Cancellation was not completed.\"}");
                        return;
                    }

                    int originalRewardPoints = account == null
                            ? 0 : account.getPoints();

                    // Do not allow cancellation to create a negative balance.
                    if (account != null
                            && originalRewardPoints < earnedPoints) {

                        sendResponse(exchange, 409,
                                "{\"success\":false,\"message\":\"Some earned points have already been used. Please resolve the reward balance before cancelling.\"}");
                        return;
                    }

                    long updatedRewardPoints =
                            (long) originalRewardPoints
                            - earnedPoints
                            + redeemedPoints;

                    if (updatedRewardPoints > Integer.MAX_VALUE) {
                        sendResponse(exchange, 409,
                                "{\"success\":false,\"message\":\"Reward balance exceeds the allowed limit\"}");
                        return;
                    }

                    // Save original stock for rollback.
                    double[] originalStock =
                            snapshotIngredientStock();

                    String previousStatus = order.getStatus();

                    boolean pickupReleased = false;
                    boolean statusChanged = false;

                    try {

                        // Restore every ingredient used by this order.
                        OrderItem[] items = order.getItems();

                        for (int i = 0; i < order.getItemCount(); i++) {

                            foodIngredientManager.restoreIngredients(
                                    items[i].getFood().getFoodId(),
                                    items[i].getQuantity());
                        }

                        // Refund redeemed points and reverse earned points.
                        if (account != null) {
                            account.setPoints(
                                    (int) updatedRewardPoints);
                        }

                        // Release the pickup reservation.
                        pickupManager.cancelPickup(
                                order.getPickupSlotId());

                        pickupReleased = true;

                        // Mark the order as cancelled.
                        orderManager.cancelOrder(orderId);
                        statusChanged = true;

                        // Save all affected backend data.
                        ingredientFileManager.saveIngredients(
                                ingredientManager);

                        rewardFileManager.saveRewards(
                                rewardManager);

                        pickupFileManager.savePickupSlots(
                                pickupManager);

                        orderFileManager.saveOrders(
                                orderManager);

                    } catch (Exception saveError) {

                        // Restore the original ingredient quantities.
                        restoreIngredientStock(originalStock);

                        // Restore the original reward balance.
                        if (account != null) {
                            account.setPoints(originalRewardPoints);
                        }

                        // Restore the original order status.
                        if (statusChanged) {
                            order.setStatus(previousStatus);
                        }

                        // Restore the pickup reservation.
                        if (pickupReleased) {
                            try {
                                pickupManager.bookPickup(
                                        order.getPickupSlotId());
                            } catch (Exception rollbackError) {
                                System.err.println(
                                        "Pickup rollback failed: "
                                        + rollbackError.getMessage());
                            }
                        }

                        // Persist the rolled-back state.
                        try {
                            ingredientFileManager.saveIngredients(
                                    ingredientManager);

                            rewardFileManager.saveRewards(
                                    rewardManager);

                            pickupFileManager.savePickupSlots(
                                    pickupManager);

                            orderFileManager.saveOrders(
                                    orderManager);

                        } catch (Exception rollbackError) {
                            System.err.println(
                                    "Cancellation rollback failed: "
                                    + rollbackError.getMessage());
                        }

                        sendResponse(exchange, 500,
                                "{\"success\":false,\"message\":\"Cancellation failed. Original data was restored where possible.\"}");
                        return;
                    }
                }

                sendResponse(exchange, 200,
                        "{\"success\":true,\"message\":\"Order cancelled. Ingredients and rewards restored, pickup capacity released.\"}");

            } catch (Exception e) {

                e.printStackTrace();

                sendResponse(exchange, 500,
                        "{\"success\":false,\"message\":\"Unable to process cancellation\"}");
            }
        });

        
        server.createContext("/api/pickup-slots", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "GET, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!exchange.getRequestMethod().equals("GET")) {
                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < pickupManager.getCount(); i++) {

                PickupSlot slot = pickupManager.getSlot(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                    .append("\"slotId\":\"").append(slot.getSlotId()).append("\",")
                    .append("\"date\":\"").append(slot.getDate()).append("\",")
                    .append("\"time\":\"").append(slot.getTime()).append("\",")
                    .append("\"capacity\":").append(slot.getCapacity()).append(",")
                    .append("\"bookedOrders\":").append(slot.getBookedOrders()).append(",")
                    .append("\"availableCapacity\":").append(slot.getAvailableCapacity()).append(",")
                    .append("\"full\":").append(slot.isFull())
                    .append("}");
            }

            json.append("]");

            sendResponse(exchange, 200, json.toString());
            
        });
        
        server.createContext("/api/pickup-slot-capacity", exchange -> {

        exchange.getResponseHeaders().add(
                "Access-Control-Allow-Origin", "*");

        exchange.getResponseHeaders().add(
                "Access-Control-Allow-Methods", "POST, OPTIONS");

        exchange.getResponseHeaders().add(
                "Access-Control-Allow-Headers", "Content-Type");

        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!exchange.getRequestMethod().equals("POST")) {
            sendResponse(exchange, 405,
                    "{\"error\":\"Method not allowed\"}");
            return;
        }

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        exchange.getRequestBody(),
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            String json = body.toString();

            String slotId = extractJsonValue(json, "slotId");
            int newCapacity = Integer.parseInt(
                    extractJsonValue(json, "capacity"));

            synchronized (pickupManager) {

                PickupSlot slot = pickupManager.getSlot(slotId);

                if (slot == null) {
                    sendResponse(exchange, 404,
                            "{\"error\":\"Pickup slot not found\"}");
                    return;
                }

                int oldCapacity = slot.getCapacity();

                try {
                    pickupManager.updateCapacity(slotId, newCapacity);
                    pickupFileManager.savePickupSlots(pickupManager);

                    sendResponse(exchange, 200,
                            "{\"success\":true,"
                            + "\"message\":\"Pickup capacity updated\","
                            + "\"slotId\":\"" + slotId + "\","
                            + "\"capacity\":" + newCapacity + "}");

                } catch (IllegalArgumentException e) {
                    sendResponse(exchange, 400,
                            "{\"error\":\"" + e.getMessage() + "\"}");

                } catch (IOException e) {
                    slot.setCapacity(oldCapacity);

                    sendResponse(exchange, 500,
                            "{\"error\":\"Unable to save pickup capacity\"}");
                }
            }

        } catch (IllegalArgumentException e) {
            sendResponse(exchange, 400,
                    "{\"error\":\"Invalid pickup capacity data\"}");
        }
    });
        
        
        server.createContext("/api/pickup-reservations", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "POST, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            sendResponse(exchange, 410,
                    "{\"error\":\"Use the order endpoint to reserve pickup slots\"}");
        });
        
        
        server.createContext("/api/promotions", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, PUT, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if ("GET".equals(exchange.getRequestMethod())) {
                StringBuilder response = new StringBuilder("[");
                for (int i = 0; i < discountManager.getCount(); i++) {
                    Discount d = discountManager.getDiscountByIndex(i);
                    if (i > 0) response.append(",");
                    response.append("{")
                        .append("\"id\":\"").append(d.getDiscountId()).append("\",")
                        .append("\"name\":\"").append(d.getName()).append("\",")
                        .append("\"type\":\"").append(d.getType().toLowerCase()).append("\",")
                        .append("\"percent\":")
                        .append("FIXED".equalsIgnoreCase(d.getType())
                                ? 0 : d.getDiscountValue()).append(",")
                        .append("\"amount\":")
                        .append("FIXED".equalsIgnoreCase(d.getType())
                                ? d.getDiscountValue() : 0).append(",")
                        .append("\"itemId\":\"").append(d.getFoodId() == null ? "" : d.getFoodId()).append("\",")
                        .append("\"itemIds\":\"").append(d.getItemIds()).append("\",")
                        .append("\"bundlePrice\":").append(d.getBundlePrice()).append(",")
                        .append("\"minSpend\":").append(d.getMinimumSpend()).append(",")
                        .append("\"maxDiscount\":").append(d.getMaxDiscount()).append(",")
                        .append("\"startDate\":\"").append(d.getStartDate()).append("\",")
                        .append("\"endDate\":\"").append(d.getEndDate()).append("\",")
                        .append("\"active\":").append(d.isActive() && (!"BUNDLE".equalsIgnoreCase(d.getType()) || (!d.getItemIds().isEmpty() && d.getBundlePrice() > 0)))
                        .append("}");
                }
                response.append("]");
                sendResponse(exchange, 200, response.toString());
                return;
            }

            if ("PUT".equals(exchange.getRequestMethod())) {
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }

                try {
                    String[] promotions = extractJsonObjects(body.toString(), "promotions");
                    DiscountManager updatedDiscounts = new DiscountManager(100);

                    for (String promotion : promotions) {
                        String id = extractJsonValue(promotion, "id");
                        String name = extractJsonValue(promotion, "name");
                        String type = extractJsonValue(promotion, "type").toUpperCase();
                        if ("PERCENTAGE".equals(type)) type = "ORDER";

                        String percentText = extractJsonValue(promotion, "percent");

                        if ("null".equals(percentText) || percentText.isEmpty()) {
                            percentText = "0";
                        }

                        double percent = Double.parseDouble(percentText);

                        String amountText = extractJsonValue(promotion, "amount");

                        if ("null".equals(amountText) || amountText.isEmpty()) {
                            amountText = "0";
                        }

                        double amount = Double.parseDouble(amountText);

                        double discountValue = "FIXED".equals(type)
                                ? amount
                                : percent;

                        String foodId = extractJsonValue(promotion, "itemId");
                        if ("null".equals(foodId) || foodId.isEmpty()) foodId = null;

                        String itemIds = extractJsonValue(promotion, "itemIds");
                        if ("null".equals(itemIds)) itemIds = "";

                        double bundlePrice = Double.parseDouble(
                                extractJsonValue(promotion, "bundlePrice"));
                        double minSpend = Double.parseDouble(
                                extractJsonValue(promotion, "minSpend"));
                        double maxDiscount = Double.parseDouble(
                                extractJsonValue(promotion, "maxDiscount"));
                        boolean active = Boolean.parseBoolean(
                                extractJsonValue(promotion, "active"));

                        String startDate = extractJsonValue(
                                promotion, "startDate");

                        String endDate = extractJsonValue(
                                promotion, "endDate");

                        if (startDate == null || "null".equals(startDate)) {
                            startDate = "";
                        }

                        if (endDate == null || "null".equals(endDate)) {
                            endDate = "";
                        }

                        Discount discount = new Discount(
                            id, name, type, discountValue, foodId,
                            itemIds, bundlePrice, minSpend,
                            maxDiscount, active, startDate, endDate
                        );
                        
                        // Add the discount to the temporary manager
                        updatedDiscounts.addDiscount(discount);
                        }
                    // Persist the fully validated list before replacing the live rules.
                    // Prevent accidental deletion of all saved promotions
                    if (updatedDiscounts.getCount() == 0
                            && discountManager.getCount() > 0) {

                        sendResponse(exchange, 400,
                                "{\"success\":false,\"message\":\"No promotions received. Existing promotions were preserved.\"}");
                        return;
                    }

                    // Save the updated promotions
                    discountFileManager.saveDiscounts(updatedDiscounts);

                    // Update the current manager
                    discountManager.clearDiscounts();

                    for (int i = 0; i < updatedDiscounts.getCount(); i++) {
                        discountManager.addDiscount(
                                updatedDiscounts.getDiscountByIndex(i)
                        );
                    }
                    sendResponse(exchange, 200,
                            "{\"success\":true,\"message\":\"Promotions saved\"}");
                } catch (Exception e) {
                        e.printStackTrace();

                        sendResponse(exchange, 400,
                                "{\"success\":false,\"message\":\"Invalid promotion data\"}");
                    }
                return;
            }

            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        });
        
        
        // Retrieve a customer's backend reward balance.
        server.createContext("/api/rewards", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "GET, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"success\":false,"
                        + "\"message\":\"Method not allowed\"}");
                return;
            }

            try {

                String path = exchange.getRequestURI().getPath();

                String prefix = "/api/rewards/";

                if (!path.startsWith(prefix)) {
                    sendResponse(exchange, 400,
                            "{\"success\":false,"
                            + "\"message\":\"Student ID is required\"}");
                    return;
                }

                String userId = path.substring(prefix.length()).trim();

                if (userId.isEmpty()
                        || !userId.matches("U\\d+")) {
                    sendResponse(exchange, 400,
                            "{\"success\":false,"
                            + "\"message\":\"Invalid student ID\"}");
                    return;
                }

                synchronized (rewardManager) {

                    RewardAccount account =
                            rewardManager.getAccount(userId);

                    int points = 0;
                    String membership = "Bronze";

                    if (account != null) {
                        points = account.getPoints();
                        membership = account.getMembershipLevel();
                    }

                    String response =
                            "{\"success\":true,"
                            + "\"userId\":\"" + userId + "\","
                            + "\"points\":" + points + ","
                            + "\"membership\":\"" + membership + "\"}";

                    sendResponse(exchange, 200, response);
                }

            } catch (Exception e) {

                e.printStackTrace();

                sendResponse(exchange, 500,
                        "{\"success\":false,"
                        + "\"message\":\"Unable to retrieve reward points\"}");
            }
        });
        
        // Update Student or Staff Profile
        server.createContext("/api/users", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods",
                    "GET, PUT, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers",
                    "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())
                    && !"PUT".equals(exchange.getRequestMethod())) {

                sendResponse(exchange, 405,
                        "{\"error\":\"Method not allowed\"}");
                return;
            }

            try {
                String path = exchange.getRequestURI().getPath();
                String[] parts = path.split("/");

                if (parts.length != 4 || parts[3].trim().isEmpty()) {
                    sendResponse(exchange, 400,
                            "{\"error\":\"Invalid user ID\"}");
                    return;
                }

                String userId = parts[3];
                
                // Retrieve the latest profile from Java backend.
                if ("GET".equals(exchange.getRequestMethod())) {

                    synchronized (userManager) {

                        User user = userManager.getUserById(userId);

                        if (user == null) {
                            sendResponse(exchange, 404,
                                    "{\"success\":false,\"error\":\"User not found\"}");
                            return;
                        }

                        String response =
                                "{"
                                + "\"success\":true,"
                                + "\"userId\":\"" + jsonEscape(user.getUserId()) + "\","
                                + "\"fullName\":\"" + jsonEscape(user.getFullName()) + "\","
                                + "\"email\":\"" + jsonEscape(user.getEmail()) + "\","
                                + "\"campusId\":\"" + jsonEscape(user.getCampusId()) + "\","
                                + "\"role\":\""
                                + (user instanceof Customer ? "customer" : "owner")
                                + "\""
                                + "}";

                        sendResponse(exchange, 200, response);
                    }

                    return;
                }

                StringBuilder body = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                String json = body.toString();

                String fullName = extractJsonValue(json, "fullName");
                String email = extractJsonValue(json, "email");
                String campusId = extractJsonValue(json, "campusId");

                synchronized (userManager) {

                    userManager.updateUserProfile(
                            userId,
                            fullName,
                            email,
                            campusId
                    );

                    // Save updated details to users.txt
                    userFileManager.saveUsers(userManager);

                    User updatedUser = userManager.getUserById(userId);

                    String response =
                            "{"
                            + "\"success\":true,"
                            + "\"userId\":\"" + jsonEscape(updatedUser.getUserId()) + "\","
                            + "\"fullName\":\"" + jsonEscape(updatedUser.getFullName()) + "\","
                            + "\"email\":\"" + jsonEscape(updatedUser.getEmail()) + "\","
                            + "\"campusId\":\"" + jsonEscape(updatedUser.getCampusId()) + "\","
                            + "\"role\":\""
                            + (updatedUser instanceof Customer ? "customer" : "owner")
                            + "\""
                            + "}";

                    sendResponse(exchange, 200, response);
                }

            } catch (Exception e) {

                String message = e.getMessage();

                if (message == null) {
                    message = "Unable to update profile.";
                }

                sendResponse(exchange, 400,
                        "{\"error\":\"" + jsonEscape(message) + "\"}");
            }
        });
        
        // Get sales report generated from Java backend orders.
        

        server.createContext("/api/orders", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            // Retrieve all backend orders for the staff dashboard.
            if ("GET".equals(exchange.getRequestMethod())) {
                handleGetOrders(exchange);
                return;
            }

            // Update an existing order's status.
            if ("PUT".equals(exchange.getRequestMethod())) {
                handleUpdateOrderStatus(exchange);
                return;
            }

            // Keep the existing POST order-creation logic.
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405,
                        "{\"success\":false,\"message\":\"Method not allowed\"}");
                return;
            }

            double[] originalStock = null;
            String orderId = null;
            boolean orderCreated = false;
            boolean pickupBooked = false;
            String pickupSlotId = null;
            RewardAccount rewardAccount = null;
            int redeemedPoints = 0;
            int earnedPoints = 0;
            boolean rewardChanged = false;

            try {

                StringBuilder requestBody = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                exchange.getRequestBody(),
                                StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        requestBody.append(line);
                    }
                }

                String json = requestBody.toString();

                orderId = extractJsonValue(json, "orderId");
                String userId = extractJsonValue(json, "userId");
                
               // Find the customer using their campus ID.
                User customer = userManager.getUserByCampusId(userId);

                if (customer == null) {
                    throw new IllegalArgumentException(
                            "Customer not found!");
                }

                // Use the customer's internal user ID for order creation.
                userId = customer.getUserId();

                String redeemedPointsText = extractJsonValue(json, "redeemedPoints");
                redeemedPoints = (redeemedPointsText == null || redeemedPointsText.trim().isEmpty())
                        ? 0 : Integer.parseInt(redeemedPointsText);

                if (redeemedPoints < 0) {
                    throw new IllegalArgumentException("Invalid redeemed points!");
                }

                if (redeemedPoints > 0 && !"Customer".equalsIgnoreCase(customer.getRole())) {
                    throw new IllegalArgumentException("Only customers can redeem reward points!");
                }

                pickupSlotId =
                        extractJsonValue(json, "pickupSlotId");

                // Check duplicate order before changing reward points.
                Order existingOrder = orderManager.getOrder(orderId);

                if (existingOrder != null) {
                    sendResponse(exchange, 409,
                            "{\"success\":false,\"orderId\":\""
                            + orderId + "\",\"message\":\"Order already exists\"}");
                    return;
                }

                rewardAccount = rewardManager.getAccount(userId);
                if (redeemedPoints > 0
                        && (rewardAccount == null
                            || rewardAccount.getPoints() < redeemedPoints)) {
                    throw new IllegalArgumentException("Insufficient reward points!");
                }

                // Reserve pickup slot as part of order creation.
                synchronized (pickupManager) {
                    if (pickupManager.getSlot(pickupSlotId) == null) {
                        throw new IllegalArgumentException(
                                "Pickup slot not found!");
                    }

                    pickupManager.bookPickup(pickupSlotId);
                    pickupBooked = true;

                    pickupFileManager.savePickupSlots(pickupManager);
                }

                // Extract items and build the Java cart.
                String[] itemObjects =
                        extractJsonObjects(json, "items");

                Cart cart = buildOrderCart(itemObjects);

                // Save original stock before making any changes.
                originalStock = snapshotIngredientStock();

                // Recalculate promotions using backend-managed rules; never trust browser totals.
                double promotionDiscount = calculatePromotionDiscount(cart);
                double afterPromotions = Math.max(0, cart.getTotal() - promotionDiscount);
                double pointsDiscount = redeemedPoints / 50.0;
                if (pointsDiscount > afterPromotions + 0.000001) {
                    throw new IllegalArgumentException("Points discount exceeds the order total!");
                }

                double finalTotal = Math.max(0, afterPromotions - pointsDiscount);

                // Redeem points only after all order and discount validations pass.
                if (redeemedPoints > 0) {
                    rewardManager.redeemPoints(userId, redeemedPoints);
                    rewardChanged = true;
                }

                // Create the order in memory using the final discounted total.
                Order order = orderManager.createOrder(
                        orderId, userId, cart, pickupSlotId, finalTotal);

                orderCreated = true;

                // Check and deduct combined ingredient usage for the entire order.
                foodIngredientManager.useIngredientsForOrder(cart);

                // Award points only to students, based on the final amount paid.
                if ("Customer".equalsIgnoreCase(customer.getRole())) {
                    if (rewardAccount == null) {
                        rewardManager.createAccount(userId);
                        rewardAccount = rewardManager.getAccount(userId);
                    }
                    earnedPoints = rewardManager.calculatePoints(finalTotal);
                    if (earnedPoints > 0) {
                        rewardAccount.addPoints(earnedPoints);
                        rewardChanged = true;
                    }
                }
                
                // Store reward information permanently with this order.
                order.setRedeemedPoints(redeemedPoints);
                order.setEarnedPoints(earnedPoints);

                // Persist the order, inventory and reward balance together.
                orderFileManager.saveOrders(orderManager);
                ingredientFileManager.saveIngredients(ingredientManager);
                rewardFileManager.saveRewards(rewardManager);

                sendResponse(exchange, 201,
                        "{\"success\":true,\"orderId\":\""
                        + orderId + "\",\"total\":" + finalTotal
                        + ",\"promotionDiscount\":" + promotionDiscount
                        + ",\"redeemedPoints\":" + redeemedPoints
                        + ",\"pointsDiscount\":" + pointsDiscount
                        + ",\"earnedPoints\":" + earnedPoints
                        + ",\"message\":\"Order saved successfully\"}");

            } catch (Exception e) {
                
                // Roll back pickup booking if order creation fails.
                if (pickupBooked && pickupSlotId != null) {
                    synchronized (pickupManager) {
                        try {
                            pickupManager.cancelPickup(pickupSlotId);
                            pickupFileManager.savePickupSlots(pickupManager);
                        } catch (Exception pickupRollbackError) {
                            System.err.println(
                                    "Pickup rollback failed: "
                                    + pickupRollbackError.getMessage()
                            );
                        }
                    }
                }

                // Roll back reward changes as well as inventory and order.
                if (rewardChanged && rewardAccount != null) {
                    if (earnedPoints > 0) {
                        rewardAccount.redeemPoints(earnedPoints);
                    }
                    if (redeemedPoints > 0) {
                        rewardAccount.addPoints(redeemedPoints);
                    }
                    try {
                        rewardFileManager.saveRewards(rewardManager);
                    } catch (Exception rewardRollbackError) {
                        System.err.println("Reward rollback save failed: "
                                + rewardRollbackError.getMessage());
                    }
                }

                // Roll back inventory and order if processing failed.
                if (originalStock != null) {
                    restoreIngredientStock(originalStock);
                }

                if (orderCreated) {
                    orderManager.removeOrder(orderId);
                }

                // Best-effort persistence of the restored state.
                try {
                    if (originalStock != null) {
                        ingredientFileManager.saveIngredients(
                                ingredientManager);
                    }

                    if (orderCreated) {
                        orderFileManager.saveOrders(orderManager);
                    }
                } catch (IOException rollbackError) {
                    System.err.println(
                            "Order rollback save failed: "
                            + rollbackError.getMessage());
                }

                System.err.println(
                        "Order creation failed: " + e.getMessage());

                int statusCode;

                if (e instanceof IOException) {
                    statusCode = 500;
                } else if (e instanceof InsufficientStockException) {
                    statusCode = 409;
                } else {
                    statusCode = 400;
                }

                String message = "Order could not be processed. Please try again.";
                if (e instanceof IllegalArgumentException
                        || e instanceof InvalidFoodException
                        || e instanceof InvalidCartException
                        || e instanceof InvalidOrderException
                        || e instanceof InvalidPickupException
                        || e instanceof InvalidRewardException
                        || e instanceof InsufficientStockException) {
                    message = e.getMessage();
                }

                sendResponse(exchange, statusCode,
                        "{\"success\":false,\"message\":\""
                        + jsonEscape(message) + "\"}");
            }
        });
        // 1. Stall Owner: 4 AI Insights Cards
        server.createContext("/api/ai/insights", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            sendResponse(exchange, 200, AiHelper.getSalesInsightsJson(foodManager, orderManager, pickupManager));
        });

        // 2. Stall Owner: 3 Smart Promotion Cards
        server.createContext("/api/ai/promotions", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            sendResponse(exchange, 200, AiHelper.getSmartPromotionsJson(foodManager, orderManager, pickupManager));
        });

        // 3. Stall Owner & Customer: SmartBite AI Assistant Chat
        server.createContext("/api/ai/chat", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            String json = body.toString();
            String question = "";
            String role = "owner";

            try {
                question = extractJsonValue(json, "message");
            } catch (Exception e) {
                try {
                    question = extractJsonValue(json, "question");
                } catch (Exception ignored) {}
            }

            try {
                role = extractJsonValue(json, "role");
            } catch (Exception ignored) {}

            String responseJson = AiHelper.chatWithAssistantJson(
                question,
                role,
                foodManager,
                orderManager,
                ingredientManager,
                discountManager,
                foodIngredientManager
            );
            sendResponse(exchange, 200, responseJson);
        });

        // 4. Student: Budget & Taste Food Recommendation
        server.createContext("/api/ai/recommend", exchange -> {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            String json = body.toString();
            double budget = Double.parseDouble(extractJsonValue(json, "budget"));
            String preference = extractJsonValue(json, "preference");
            String recommendation = AiHelper.getFoodRecommendation(budget, preference);
            sendResponse(exchange, 200, "{\"success\":true,\"recommendation\":\"" + jsonEscape(recommendation) + "\"}");
        });
    }
    
    
private void handleGetOrders(HttpExchange exchange)
        throws IOException {

    StringBuilder json = new StringBuilder("[");
    
    // Optional student filter. Without userId, return all orders for staff.
    String requestedUserId = null;
    String query = exchange.getRequestURI().getQuery();

    if (query != null) {
        for (String parameter : query.split("&")) {
            if (parameter.startsWith("userId=")) {
                requestedUserId = parameter.substring("userId=".length());
                break;
            }
        }
    }

    for (int i = 0; i < orderManager.getCount(); i++) {

        Order order = orderManager.getOrder(i);

        // Return only the requested student's orders when userId is supplied.
        if (requestedUserId != null
                && !requestedUserId.equals(order.getUserId())) {
            continue;
        }

        if (json.length() > 1) {
            json.append(",");
        }

        User customer = userManager.getUserById(order.getUserId());

        PickupSlot slot = pickupManager.getSlot(
                order.getPickupSlotId());

        json.append("{");

        json.append("\"orderId\":\"")
                .append(jsonEscape(order.getOrderId())).append("\",");

        json.append("\"userId\":\"")
                .append(jsonEscape(order.getUserId())).append("\",");

        json.append("\"status\":\"")
                .append(jsonEscape(order.getStatus())).append("\",");
        
        json.append("\"createdAt\":\"")
                .append(jsonEscape(order.getCreatedAt())).append("\",");

        json.append("\"total\":")
                .append(order.getTotalAmount()).append(",");

        json.append("\"pickupSlotId\":\"")
                .append(jsonEscape(order.getPickupSlotId())).append("\",");

        // Customer information
        json.append("\"customer\":{");

        json.append("\"fullName\":\"")
                .append(jsonEscape(
                        customer == null ? "Customer" : customer.getFullName()))
                .append("\",");

        json.append("\"campusId\":\"")
                .append(jsonEscape(
                        customer == null ? "" : customer.getCampusId()))
                .append("\",");

        json.append("\"email\":\"")
                .append(jsonEscape(
                        customer == null ? "" : customer.getEmail()))
                .append("\"},");

        // Pickup information
        json.append("\"pickup\":{");

        json.append("\"date\":\"")
                .append(jsonEscape(
                        slot == null ? "" : slot.getDate()))
                .append("\",");

        json.append("\"window\":\"")
                .append(jsonEscape(
                        slot == null ? "" : slot.getTime()))
                .append("\"},");

        // Ordered items
        json.append("\"items\":[");

        OrderItem[] items = order.getItems();

        for (int j = 0; j < order.getItemCount(); j++) {

            if (j > 0) {
                json.append(",");
            }

            OrderItem item = items[j];
            Food food = item.getFood();

            json.append("{");

            json.append("\"id\":\"")
                    .append(jsonEscape(food.getFoodId())).append("\",");

            json.append("\"foodId\":\"")
                    .append(jsonEscape(food.getFoodId())).append("\",");

            json.append("\"name\":\"")
                    .append(jsonEscape(item.getOriginalFoodName())).append("\",");

            json.append("\"category\":\"")
                    .append(jsonEscape(food.getCategory())).append("\",");

            json.append("\"price\":")
                    .append(item.getOriginalFoodPrice()).append(",");

            json.append("\"quantity\":")
                    .append(item.getQuantity()).append(",");

            json.append("\"addOnPrice\":")
                    .append(item.getAddOnPrice()).append(",");

            json.append("\"lineTotal\":")
                    .append(item.getSubtotal()).append(",");

            json.append("\"customizations\":")
                    .append(customizationToJson(item.getCustomization()));

            json.append("}");
        }

        json.append("]}");
    }

    json.append("]");

    sendResponse(exchange, 200, json.toString());
}


private void handleUpdateOrderStatus(HttpExchange exchange)
        throws IOException {

    StringBuilder body = new StringBuilder();

    try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(
                    exchange.getRequestBody(),
                    StandardCharsets.UTF_8))) {

        String line;

        while ((line = reader.readLine()) != null) {
            body.append(line);
        }
    }

    String orderId = null;
    Order order = null;
    String previousStatus = null;

    try {

        orderId = extractJsonValue(body.toString(), "orderId");
        String newStatus = extractJsonValue(body.toString(), "status");

        if (orderId == null || orderId.trim().isEmpty()) {
            sendResponse(exchange, 400,
                    "{\"success\":false,\"message\":\"Order ID is required\"}");
            return;
        }

        if ("Cancelled".equalsIgnoreCase(newStatus)) {
            sendResponse(exchange, 400,
                    "{\"success\":false,\"message\":\"Use the cancellation endpoint to cancel an order\"}");
            return;
        }

        synchronized (orderManager) {

            order = orderManager.getOrder(orderId);

            if (order == null) {
                sendResponse(exchange, 404,
                        "{\"success\":false,\"message\":\"Order not found\"}");
                return;
            }

            previousStatus = order.getStatus();

            // Validate and update the status.
            orderManager.updateOrderStatus(orderId, newStatus);

            try {
                orderFileManager.saveOrders(orderManager);

            } catch (IOException saveError) {

                // Restore the previous status if saving fails.
                order.setStatus(previousStatus);

                sendResponse(exchange, 500,
                        "{\"success\":false,\"message\":\"Unable to save order status\"}");
                return;
            }
        }

        sendResponse(exchange, 200,
                "{\"success\":true,"
                + "\"orderId\":\"" + jsonEscape(orderId) + "\","
                + "\"status\":\"" + jsonEscape(order.getStatus()) + "\","
                + "\"message\":\"Order status updated successfully\"}");

    } catch (Exception e) {

        e.printStackTrace();

        sendResponse(exchange, 400,
                "{\"success\":false,\"message\":\"Invalid order status update\"}");
    }
}


        // Convert stored customization data into a JSON object.
        private String customizationToJson(String customization) {

            StringBuilder json = new StringBuilder("{");

            if (customization == null || customization.trim().isEmpty()) {
                return "{}";
            }

            String[] options = customization.split(";");

            boolean first = true;

            for (String option : options) {

                String[] parts = option.split("=", 2);

                if (parts.length != 2) {
                    continue;
                }

                if (!first) {
                    json.append(",");
                }

                json.append("\"")
                        .append(jsonEscape(parts[0].trim()))
                        .append("\":\"")
                        .append(jsonEscape(parts[1].trim()))
                        .append("\"");

                first = false;
            }

            json.append("}");

            return json.toString();
        }


        // Escape strings before placing them inside JSON responses.
        private String jsonEscape(String value) {

            if (value == null) {
                return "";
            }

            StringBuilder escaped = new StringBuilder();

            for (int i = 0; i < value.length(); i++) {

                char c = value.charAt(i);

                switch (c) {
                    case '"':
                        escaped.append("\\\"");
                        break;
                    case '\\':
                        escaped.append("\\\\");
                        break;
                    case '\n':
                        escaped.append("\\n");
                        break;
                    case '\r':
                        escaped.append("\\r");
                        break;
                    case '\t':
                        escaped.append("\\t");
                        break;
                    default:
                        if (c < 32) {
                            escaped.append(' ');
                        } else {
                            escaped.append(c);
                        }
                }
            }

            return escaped.toString();
        }


    public void start() {

        server.start();

        System.out.println(
                "SmartBite API server started at http://localhost:8080");
        }

        private void handleAddFood(HttpExchange exchange)
            throws IOException {

            StringBuilder body = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody()))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            try {
                String json = body.toString();

                String foodId = extractJsonString(json, "foodId");
                String name = extractJsonString(json, "name");
                String description = extractJsonString(json, "description");
                String category = extractJsonString(json, "category");

                double price = Double.parseDouble(
                        extractJsonString(json, "price"));

                boolean manualAvailable = Boolean.parseBoolean(
                    extractJsonString(json, "manualAvailable"));

                boolean stockAvailable = Boolean.parseBoolean(
                        extractJsonString(json, "stockAvailable"));

                Food food = new Food(
                        foodId, name, description,
                        category, price, manualAvailable);

                food.setManualAvailable(manualAvailable);
                food.setStockAvailable(stockAvailable);

                foodManager.addFood(food);
                foodFileManager.saveFoods(foodManager);

                sendResponse(exchange, 201,
                        "{\"message\":\"Food added successfully\"}");

            } catch (InvalidFoodException |
                    DuplicateFoodException |
                    IllegalArgumentException e) {

                sendResponse(exchange, 400,
                        "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
        
        private void handleUpdateFood(HttpExchange exchange)
        throws IOException {

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody()))) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            String json = body.toString();

            String foodId = extractJsonString(json, "foodId");
            String name = extractJsonString(json, "name");
            String description = extractJsonString(json, "description");
            String category = extractJsonString(json, "category");

            double price = Double.parseDouble(
                    extractJsonString(json, "price"));

            boolean manualAvailable = Boolean.parseBoolean(
                    extractJsonString(json, "manualAvailable"));

            boolean stockAvailable = Boolean.parseBoolean(
                    extractJsonString(json, "stockAvailable"));

            Food existingFood = foodManager.searchFoodById(foodId);

            if (existingFood == null) {
                sendResponse(exchange, 404,
                        "{\"error\":\"Food not found\"}");
                return;
            }

            foodManager.updateFood(
                    foodId, name, description, category, price);

            existingFood.setManualAvailable(manualAvailable);
            existingFood.setStockAvailable(stockAvailable);

            foodFileManager.saveFoods(foodManager);

            sendResponse(exchange, 200,
                    "{\"message\":\"Food updated successfully\"}");

        } catch (InvalidFoodException |
                 IllegalArgumentException e) {

            sendResponse(exchange, 400,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

        private void handleUpdateIngredient(HttpExchange exchange)
            throws IOException {

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody()))) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            String json = body.toString();

            String ingredientId =
                    extractJsonString(json, "ingredientId");

            double quantity = Double.parseDouble(
                    extractJsonString(json, "quantity"));

            ingredientManager.updateStock(ingredientId, quantity);

            // Recalculate food availability
            for (int i = 0; i < foodManager.getCount(); i++) {

                Food food = foodManager.getFood(i);

                boolean enoughStock =
                        foodIngredientManager.hasEnoughIngredients(
                                food.getFoodId(), 1);

                food.setStockAvailable(enoughStock);
            }

            // Save updated data
            ingredientFileManager.saveIngredients(ingredientManager);
            foodFileManager.saveFoods(foodManager);

            sendResponse(exchange, 200,
                    "{\"message\":\"Ingredient stock updated successfully\"}");

        } catch (InvalidIngredientException |
            InvalidFoodException |
            IllegalArgumentException e) {

            sendResponse(exchange, 400,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
        
    private void handleAddIngredient(HttpExchange exchange)
        throws IOException {

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody()))) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            String json = body.toString();

            String ingredientId =
                    extractJsonString(json, "ingredientId");

            String name =
                    extractJsonString(json, "name");

            double quantity = Double.parseDouble(
                    extractJsonString(json, "quantity"));

            String unit =
                    extractJsonString(json, "unit");

            double reorderLevel = Double.parseDouble(
                    extractJsonString(json, "reorderLevel"));

            Ingredient ingredient = new Ingredient(
                    ingredientId,
                    name,
                    quantity,
                    unit,
                    reorderLevel
            );

            ingredientManager.addIngredient(ingredient);

            ingredientFileManager.saveIngredients(ingredientManager);

            sendResponse(exchange, 201,
                    "{\"message\":\"Ingredient added successfully\"}");

        } catch (InvalidIngredientException |
                 IllegalArgumentException e) {

            sendResponse(exchange, 400,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
    
    private void handleGetFoodIngredients(HttpExchange exchange)
        throws IOException {

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < foodIngredientManager.getCount(); i++) {

            FoodIngredient relationship =
                    foodIngredientManager.getFoodIngredient(i);

            if (relationship != null) {

                if (json.length() > 1) {
                    json.append(",");
                }

                json.append("{")
                    .append("\"foodId\":\"")
                    .append(relationship.getFoodId())
                    .append("\",")
                    .append("\"ingredientId\":\"")
                    .append(relationship.getIngredientId())
                    .append("\",")
                    .append("\"quantityRequired\":")
                    .append(relationship.getQuantityRequired())
                    .append("}");
            }
        }

        json.append("]");

        sendResponse(exchange, 200, json.toString());
    }
    
    private void handleAddFoodIngredient(HttpExchange exchange)
        throws IOException {

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody()))) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            String json = body.toString();

            String foodId = extractJsonString(json, "foodId");
            String ingredientId = extractJsonString(json, "ingredientId");

            double quantityRequired = Double.parseDouble(
                    extractJsonString(json, "quantityRequired"));

            FoodIngredient relationship = new FoodIngredient(
                    foodId,
                    ingredientId,
                    quantityRequired
            );

            String replaceExisting =
                extractJsonString(json, "replaceExisting");

        if ("true".equalsIgnoreCase(replaceExisting)) {
            foodIngredientManager.deleteRelationshipsByFoodId(foodId);
        }

            foodIngredientManager.addFoodIngredient(relationship);

            relationshipFileManager.saveRelationships(
                    foodIngredientManager);

            sendResponse(exchange, 201,
                    "{\"message\":\"Relationship saved successfully\"}");

        } catch (InvalidFoodException |
                InvalidIngredientException |
                IllegalArgumentException e) {

            sendResponse(exchange, 400,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
    
    private void handleDeleteIngredient(HttpExchange exchange)
            throws IOException {

        String query = exchange.getRequestURI().getQuery();

        if (query == null || !query.startsWith("ingredientId=")) {
            sendResponse(exchange, 400,
                    "{\"error\":\"Ingredient ID is required\"}");
            return;
        }

        String ingredientId = query.substring("ingredientId=".length());

        try {
            foodIngredientManager.deleteIngredientIfUnused(ingredientId);

            ingredientFileManager.saveIngredients(ingredientManager);

            sendResponse(exchange, 200,
                    "{\"message\":\"Ingredient deleted successfully\"}");

        } catch (InvalidIngredientException e) {

            sendResponse(exchange, 409,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }


    private void handleDeleteFood(HttpExchange exchange)
        throws IOException {

        String query = exchange.getRequestURI().getQuery();

        if (query == null || !query.startsWith("foodId=")) {
            sendResponse(exchange, 400,
                    "{\"error\":\"Food ID is required\"}");
            return;
        }

        String foodId = query.substring("foodId=".length());

        try {
            foodIngredientManager.deleteRelationshipsByFoodId(foodId);

            relationshipFileManager.saveRelationships(
                    foodIngredientManager);
            
            foodManager.deleteFood(foodId);
            
            foodFileManager.saveFoods(foodManager);

            sendResponse(exchange, 200,
                    "{\"message\":\"Food deleted successfully\"}");

        } catch (InvalidFoodException e) {

            sendResponse(exchange, 404,
                    "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
    
    private String extractJsonString(String json, String key) {

        String searchKey = "\"" + key + "\"";

        int keyIndex = json.indexOf(searchKey);

        if (keyIndex == -1) {
            throw new IllegalArgumentException(
                    "Missing field: " + key);
        }

        int colonIndex = json.indexOf(":", keyIndex);

        int start = colonIndex + 1;

        while (start < json.length() &&
                Character.isWhitespace(json.charAt(start))) {
            start++;
        }

        if (json.charAt(start) == '"') {

            start++;

            int end = json.indexOf('"', start);

            if (end == -1) {
                throw new IllegalArgumentException(
                        "Invalid field: " + key);
            }

            return json.substring(start, end);
        }

        int end = start;

        while (end < json.length() &&
                json.charAt(end) != ',' &&
                json.charAt(end) != '}') {
            end++;
        }

        return json.substring(start, end).trim();
    }
    
    
    private String[] extractJsonObjects(String json, String key)
            throws IllegalArgumentException {

        String searchKey = "\"" + key + "\"";
        int keyIndex = json.indexOf(searchKey);

        if (keyIndex == -1) {
            throw new IllegalArgumentException(
                    "Missing field: " + key);
        }

        int arrayStart = json.indexOf("[", keyIndex);

        if (arrayStart == -1) {
            throw new IllegalArgumentException(
                    "Invalid array: " + key);
        }

        String[] objects = new String[50];
        int count = 0;
        int i = arrayStart + 1;

        while (i < json.length()) {

            while (i < json.length() &&
                    (Character.isWhitespace(json.charAt(i)) ||
                     json.charAt(i) == ',')) {
                i++;
            }

            if (i >= json.length() || json.charAt(i) == ']') {
                break;
            }

            if (json.charAt(i) != '{') {
                throw new IllegalArgumentException(
                        "Invalid item in array: " + key);
            }

            int objectStart = i;
            int depth = 0;
            boolean inString = false;
            boolean escaped = false;

            while (i < json.length()) {

                char c = json.charAt(i);

                if (inString) {
                    if (escaped) {
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == '"') {
                        inString = false;
                    }
                } else {
                    if (c == '"') {
                        inString = true;
                    } else if (c == '{') {
                        depth++;
                    } else if (c == '}') {
                        depth--;

                        if (depth == 0) {
                            i++;
                            break;
                        }
                    }
                }

                i++;
            }

            if (depth != 0 || inString) {
                throw new IllegalArgumentException(
                        "Invalid JSON object in: " + key);
            }

            if (count >= objects.length) {
                throw new IllegalArgumentException(
                        "Too many order items!");
            }

            objects[count] =
                    json.substring(objectStart, i);

            count++;
        }

        String[] result = new String[count];

        for (int j = 0; j < count; j++) {
            result[j] = objects[j];
        }

        return result;
    }
    
    
    private String extractJsonValue(String json, String key) {

        String searchKey = "\"" + key + "\"";
        int keyIndex = json.indexOf(searchKey);

        if (keyIndex == -1) {
            throw new IllegalArgumentException(
                    "Missing field: " + key);
        }

        int colonIndex = json.indexOf(":", keyIndex);
        int start = colonIndex + 1;

        while (start < json.length() &&
                Character.isWhitespace(json.charAt(start))) {
            start++;
        }

        if (start >= json.length()) {
            throw new IllegalArgumentException(
                    "Invalid field: " + key);
        }

        if (json.charAt(start) == '"') {

            StringBuilder value = new StringBuilder();
            boolean escaped = false;

            for (int i = start + 1; i < json.length(); i++) {

                char c = json.charAt(i);

                if (escaped) {
                    switch (c) {
                        case '"':
                        case '\\':
                        case '/':
                            value.append(c);
                            break;
                        case 'n':
                            value.append('\n');
                            break;
                        case 'r':
                            value.append('\r');
                            break;
                        case 't':
                            value.append('\t');
                            break;
                        default:
                            value.append(c);
                    }

                    escaped = false;

                } else if (c == '\\') {
                    escaped = true;

                } else if (c == '"') {
                    return value.toString();

                } else {
                    value.append(c);
                }
            }

            throw new IllegalArgumentException(
                    "Invalid string field: " + key);
        }

        int end = start;

        while (end < json.length() &&
                json.charAt(end) != ',' &&
                json.charAt(end) != '}' &&
                json.charAt(end) != ']') {
            end++;
        }

        return json.substring(start, end).trim();
    }

    
    private String extractCustomizations(String itemJson) {

        String searchKey = "\"customizations\"";
        int keyIndex = itemJson.indexOf(searchKey);

        if (keyIndex == -1) {
            return "";
        }

        int objectStart = itemJson.indexOf("{", keyIndex);

        if (objectStart == -1) {
            return "";
        }

        int depth = 0;
        int objectEnd = -1;
        boolean inString = false;
        boolean escaped = false;

        for (int i = objectStart; i < itemJson.length(); i++) {

            char c = itemJson.charAt(i);

            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;

                    if (depth == 0) {
                        objectEnd = i;
                        break;
                    }
                }
            }
        }

        if (objectEnd == -1) {
            throw new IllegalArgumentException(
                    "Invalid customizations object!");
        }

        String customizationJson =
                itemJson.substring(objectStart, objectEnd + 1);

        StringBuilder result = new StringBuilder();
        int position = 1;

        while (position < customizationJson.length() - 1) {

            while (position < customizationJson.length() &&
                    (Character.isWhitespace(
                            customizationJson.charAt(position)) ||
                     customizationJson.charAt(position) == ',')) {
                position++;
            }

            if (position >= customizationJson.length() - 1) {
                break;
            }

            if (customizationJson.charAt(position) != '"') {
                throw new IllegalArgumentException(
                        "Invalid customization key!");
            }

            int keyEnd = customizationJson.indexOf('"', position + 1);

            if (keyEnd == -1) {
                throw new IllegalArgumentException(
                        "Invalid customization key!");
            }

            String key = customizationJson.substring(
                    position + 1, keyEnd);

            int colon = customizationJson.indexOf(":", keyEnd);

            if (colon == -1) {
                throw new IllegalArgumentException(
                        "Invalid customization value!");
            }

            String value = extractJsonValue(
                customizationJson.substring(position),
                key);

            if (result.length() > 0) {
                result.append(";");
            }

            result.append(key).append("=").append(value);

            int comma = customizationJson.indexOf(",", colon);

            if (comma == -1) {
                break;
            }

            position = comma + 1;
        }

        return result.toString();
    }
    
    
    private double calculateAddOnPrice(
            String category, String customization) {

        double addOnPrice = 0;

        if (customization == null || customization.isEmpty()) {
            return 0;
        }

        String[] options = customization.split(";");

        for (int i = 0; i < options.length; i++) {

            String[] parts = options[i].split("=", 2);

            if (parts.length != 2) {
                continue;
            }

            String key = parts[0].trim();
            String value = parts[1].trim();

            if ("Rice".equalsIgnoreCase(category)) {

                if ("ricePortion".equals(key) &&
                        "extra".equalsIgnoreCase(value)) {
                    addOnPrice += 1.50;
                }

                if ("addEgg".equals(key) &&
                        "yes".equalsIgnoreCase(value)) {
                    addOnPrice += 1.00;
                }

            } else if ("Noodles".equalsIgnoreCase(category)) {

                if ("noodlePortion".equals(key) &&
                        "extra".equalsIgnoreCase(value)) {
                    addOnPrice += 1.50;
                }

                if ("addEgg".equals(key) &&
                        "yes".equalsIgnoreCase(value)) {
                    addOnPrice += 1.00;
                }

            } else if ("Snacks".equalsIgnoreCase(category)) {

                if ("sauce".equals(key) &&
                        "extra".equalsIgnoreCase(value)) {
                    addOnPrice += 0.50;
                }

                if ("portion".equals(key) &&
                        "extra".equalsIgnoreCase(value)) {
                    addOnPrice += 2.00;
                }
            }
        }

        return Math.round(addOnPrice * 100.0) / 100.0;
    }
    
    
    // Availability is derived from current ingredients, including after restocking.
    // A persisted flag can be stale by the time a customer checks out.
    private void refreshFoodStockAvailability(Food food) {
        boolean inStock;
        try {
            inStock = foodIngredientManager.hasEnoughIngredients(food.getFoodId(), 1);
        } catch (InvalidFoodException | InvalidIngredientException e) {
            inStock = false;
        }
        food.setStockAvailable(inStock);
    }

    private Cart buildOrderCart(String[] itemObjects)
        throws InvalidFoodException,
               InvalidIngredientException,
               InsufficientStockException,
               InvalidCartException {

        if (itemObjects == null || itemObjects.length == 0) {
            throw new InvalidCartException("Order has no items!");
        }

        Cart cart = new Cart(10);

        for (int i = 0; i < itemObjects.length; i++) {

            String itemJson = itemObjects[i];

            String foodId = extractJsonValue(itemJson, "foodId");
            String quantityText =
                    extractJsonValue(itemJson, "quantity");

            int quantity;

            try {
                quantity = Integer.parseInt(quantityText);
            } catch (NumberFormatException e) {
                throw new InvalidCartException(
                        "Invalid item quantity!");
            }

            if (quantity <= 0) {
                throw new InvalidCartException(
                        "Quantity must be greater than zero!");
            }

            Food food = foodManager.searchFoodById(foodId);

            if (food == null) {
                throw new InvalidFoodException(
                        "Food not found: " + foodId);
            }

            refreshFoodStockAvailability(food);
            if (!food.isManualAvailable()) {
                throw new InvalidFoodException(
                        food.getName() + " is unavailable!");
            }

            if (!foodIngredientManager.hasEnoughIngredients(
                    foodId, quantity)) {
                throw new InsufficientStockException(
                        "Not enough stock for " + food.getName()
                        + ". Please reduce the quantity or choose another food.");
            }
            
            String customization =
                    extractCustomizations(itemJson);

            double addOnPrice = calculateAddOnPrice(
                    food.getCategory(), customization);

            cart.addItem(
                    food,
                    quantity,
                    customization,
                    addOnPrice
            );
        }

        return cart;
    }
    
    private double calculatePromotionDiscount(Cart cart) {
        int count = cart.getCount();
        int[] remaining = new int[count];
        double[] unitPrices = new double[count];
        String[] foodIds = new String[count];
        double baseSubtotal = 0.0;

        for (int i = 0; i < count; i++) {
            OrderItem item = cart.getItem(i);
            remaining[i] = item.getQuantity();
            foodIds[i] = item.getFood().getFoodId();
            unitPrices[i] = item.getFood().getPrice();
            baseSubtotal += unitPrices[i] * remaining[i];
        }

        double addOns = Math.max(0.0, cart.getTotal() - baseSubtotal);
        double bundleDiscount = 0.0;
        double itemDiscount = 0.0;

        // 1. Bundle promotions: apply first and reserve matched quantities.
        for (int d = 0; d < discountManager.getCount(); d++) {
            Discount promo = discountManager.getDiscountByIndex(d);
            if (!promo.isActiveOn(LocalDate.now()) || !"BUNDLE".equalsIgnoreCase(promo.getType())) continue;

            String[] requiredIds = promo.getItemIds().split(",");
            if (requiredIds.length < 2) continue;

            int pairs = Integer.MAX_VALUE;
            double originalBundlePrice = 0.0;
            boolean valid = true;

            for (String requiredId : requiredIds) {
                String id = requiredId.trim();
                int available = 0;
                double price = 0.0;
                for (int i = 0; i < count; i++) {
                    if (foodIds[i].equalsIgnoreCase(id)) {
                        available += remaining[i];
                        price = unitPrices[i];
                    }
                }
                if (available == 0) { valid = false; break; }
                pairs = Math.min(pairs, available);
                originalBundlePrice += price;
            }

            if (!valid || pairs <= 0) continue;
            double saving = Math.max(0.0, originalBundlePrice - promo.getBundlePrice()) * pairs;
            bundleDiscount += saving;

            for (String requiredId : requiredIds) {
                int needed = pairs;
                for (int i = 0; i < count && needed > 0; i++) {
                    if (foodIds[i].equalsIgnoreCase(requiredId.trim())) {
                        int used = Math.min(remaining[i], needed);
                        remaining[i] -= used;
                        needed -= used;
                    }
                }
            }
        }

        bundleDiscount = Math.round(bundleDiscount * 100.0) / 100.0;

        // 2. Item promotions: apply the best percentage to remaining quantities.
        for (int i = 0; i < count; i++) {
            if (remaining[i] <= 0) continue;
            double bestPercent = 0.0;
            for (int d = 0; d < discountManager.getCount(); d++) {
                Discount promo = discountManager.getDiscountByIndex(d);
                if (promo.isActiveOn(LocalDate.now())
                        && "ITEM".equalsIgnoreCase(promo.getType())
                        && (
                            "ALL".equalsIgnoreCase(promo.getFoodId())
                            || foodIds[i].equalsIgnoreCase(promo.getFoodId())
                        )) {
                    bestPercent = Math.max(
                        bestPercent,
                        promo.getDiscountValue()
                    );
                }
            }
            itemDiscount += unitPrices[i] * remaining[i] * bestPercent / 100.0;
            remaining[i] = 0;
        }

        itemDiscount = Math.round(itemDiscount * 100.0) / 100.0;

        // 3. Apply only the single best qualifying order promotion.
        double eligibleOrderAmount = Math.max(0.0,
                baseSubtotal + addOns - bundleDiscount - itemDiscount);
        double bestOrderDiscount = 0.0;
        for (int d = 0; d < discountManager.getCount(); d++) {
            Discount promo = discountManager.getDiscountByIndex(d);
            if (promo.isActiveOn(LocalDate.now()) && "ORDER".equalsIgnoreCase(promo.getType())
                    && baseSubtotal + addOns >= promo.getMinimumSpend()) {
                double amount = eligibleOrderAmount * promo.getDiscountValue() / 100.0;
                if (promo.getMaxDiscount() > 0) amount = Math.min(amount, promo.getMaxDiscount());
                bestOrderDiscount = Math.max(bestOrderDiscount, amount);
            }
        }

        bestOrderDiscount = Math.round(bestOrderDiscount * 100.0) / 100.0;
        double total = bundleDiscount + itemDiscount + bestOrderDiscount;
        return Math.round(Math.min(total, cart.getTotal()) * 100.0) / 100.0;
    }

    private double[] snapshotIngredientStock() {

        double[] quantities =
                new double[ingredientManager.getCount()];

        for (int i = 0; i < ingredientManager.getCount(); i++) {
            quantities[i] =
                    ingredientManager.getIngredient(i).getQuantity();
        }

        return quantities;
    }

    private void restoreIngredientStock(double[] quantities) {

        for (int i = 0; i < quantities.length; i++) {

            Ingredient ingredient =
                    ingredientManager.getIngredient(i);

            if (ingredient != null) {
                ingredient.setQuantity(quantities[i]);
            }
        }
    }


    private void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response) throws IOException {

        byte[] responseBytes =
                response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().add(
                "Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(
                statusCode, responseBytes.length);

        try (OutputStream output =
                     exchange.getResponseBody()) {

            output.write(responseBytes);
        }
    }
}
