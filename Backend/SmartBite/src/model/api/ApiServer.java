
package model.api;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import model.food.FoodManager;
import model.food.Food;

public class ApiServer {

    private HttpServer server;
    private FoodManager foodManager;

    public ApiServer(int port, FoodManager foodManager)
        throws IOException {

        this.foodManager = foodManager;

        server = HttpServer.create(
                new InetSocketAddress(port), 0);

        server.createContext("/api/foods", exchange -> {

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Origin", "*");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Methods",
                    "GET, OPTIONS");

            exchange.getResponseHeaders().add(
                    "Access-Control-Allow-Headers",
                    "Content-Type");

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
                json.append("\"available\":").append(food.isAvailable());
                json.append("}");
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
