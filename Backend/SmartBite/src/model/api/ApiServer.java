
package model.api;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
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

public class ApiServer {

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

    public ApiServer(int port,
             FoodManager foodManager,
             IngredientManager ingredientManager,
             FoodIngredientManager foodIngredientManager,
             OrderManager orderManager,
             OrderFileManager orderFileManager,
             PickupManager pickupManager,
             PickupFileManager pickupFileManager)
        throws IOException {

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

            server = HttpServer.create(
                    new InetSocketAddress("0.0.0.0", port), 0);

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

        } catch (InvalidFoodException |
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

        } catch (InvalidFoodException |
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
                 NumberFormatException e) {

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

        } catch (InvalidFoodException e) {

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
