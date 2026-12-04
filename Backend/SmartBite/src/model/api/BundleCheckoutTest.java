package model.api;

import com.sun.net.httpserver.HttpServer;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import model.discount.*;
import model.food.*;
import model.inventory.*;
import model.order.*;
import model.pickup.*;
import model.reward.*;
import model.user.*;

/** HTTP regressions with synthetic customers and isolated temporary data files. */
public class BundleCheckoutTest {
    private static int failures;

    public static void main(String[] args) throws Exception {
        run("bundle discount is saved with the order", () -> {
            try (Fixture f = new Fixture()) {
                HttpResponse<String> response = f.order("BUNDLE", 1, true, false);
                check(response.statusCode() == 201, response.body());
                check(response.body().contains("\"promotionDiscount\":1.5"), response.body());
                check(response.body().contains("\"total\":9.5"), response.body());
                check(f.orders.getOrder("BUNDLE").getTotalAmount() == 9.5, "Discounted order total not saved");
                check(Math.abs(f.rice.getQuantity() - 9.8) < 0.000001, "Wrong inventory deduction");
                check(f.pickup.getSlot("TEST-SLOT").getBookedOrders() == 1, "Pickup not reserved");
            }
        });
        run("multiple bundles preserve paid add-ons", () -> {
            try (Fixture f = new Fixture()) {
                HttpResponse<String> response = f.order("ADDONS", 2, true, true);
                check(response.statusCode() == 201, response.body());
                check(response.body().contains("\"promotionDiscount\":3.0"), response.body());
                check(response.body().contains("\"total\":22.0"), response.body());
            }
        });
        run("a bundle requires both foods", () -> {
            try (Fixture f = new Fixture()) {
                HttpResponse<String> response = f.order("ONE-FOOD", 1, false, false);
                check(response.statusCode() == 201, response.body());
                check(response.body().contains("\"promotionDiscount\":0.0"), response.body());
                check(response.body().contains("\"total\":7.5"), response.body());
            }
        });
        run("menu availability follows ingredient stock", () -> {
            try (Fixture f = new Fixture()) {
                f.rice.setQuantity(0);
                check(f.foods.searchFoodById("F002").isAvailable(), "Fixture needs a stale availability flag");
                String food = nasiLemak(f.get("/api/foods").body());
                check(food.contains("\"stockAvailable\":false"), food);
                check(food.contains("\"available\":false"), food);
                f.rice.setQuantity(10);
                food = nasiLemak(f.get("/api/foods").body());
                check(food.contains("\"available\":true"), "Restocked food did not become available: " + food);
                f.foods.searchFoodById("F002").setManualAvailable(false);
                check(nasiLemak(f.get("/api/foods").body()).contains("\"available\":false"), "Manual availability was overridden");
            }
        });
        run("out-of-stock bundle explains the rejection and rolls back", () -> {
            try (Fixture f = new Fixture()) {
                f.rice.setQuantity(0);
                HttpResponse<String> response = f.order("NO-STOCK", 1, true, false);
                check(response.statusCode() == 409, response.body());
                check(response.body().contains("Nasi Lemak"), "Food name missing: " + response.body());
                check(!response.body().contains("Order could not be processed"), "Generic failure hides the stock problem");
                check(f.orders.getCount() == 0, "Failed order was saved");
                check(f.pickup.getSlot("TEST-SLOT").getBookedOrders() == 0, "Failed order retained a pickup reservation");
                check(f.rice.getQuantity() == 0, "Failure changed stock");
            }
        });
        run("restocking permits the same bundle order without changing the voucher", () -> {
            try (Fixture f = new Fixture()) {
                f.rice.setQuantity(0);
                f.get("/api/foods");
                check(f.order("RETRY", 1, true, false).statusCode() == 409, "Stockless order should fail");
                f.rice.setQuantity(10);
                HttpResponse<String> response = f.order("RETRY", 1, true, false);
                check(response.statusCode() == 201, response.body());
                check(response.body().contains("\"total\":9.5"), response.body());
            }
        });
        run("bundle and order discounts stack without discounting bundled units twice", () -> {
            try (Fixture f = new Fixture()) {
                f.discounts.addDiscount(new Discount("ITEM", "Food discount", "ITEM", 15, "F002", 0, true));
                f.discounts.addDiscount(new Discount("ORDER", "Order discount", "ORDER", 10, "ALL", 0, true));
                HttpResponse<String> response = f.order("STACK", 1, true, false);
                check(response.statusCode() == 201, response.body());
                check(response.body().contains("\"promotionDiscount\":2.45"), response.body());
                check(Math.abs(f.orders.getOrder("STACK").getTotalAmount() - 8.55) < 0.000001, response.body());
            }
        });
        if (failures > 0) throw new AssertionError(failures + " bundle checkout regression(s) failed");
        System.out.println("All 7 bundle checkout regressions passed.");
    }

    private static String nasiLemak(String body) {
        int start = body.indexOf("{\"foodId\":\"F002\"");
        check(start >= 0, body);
        return body.substring(start, body.indexOf('}', start) + 1);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void run(String name, Test test) throws Exception {
        try {
            test.run();
            System.out.println("PASS: " + name);
        } catch (AssertionError error) {
            failures++;
            System.out.println("FAIL: " + name + ": " + error.getMessage());
        }
    }

    private interface Test { void run() throws Exception; }

    private static class Fixture implements AutoCloseable {
        final Path directory = Files.createTempDirectory("smartbite-bundle-checkout-");
        final UserManager users = new UserManager(10);
        final FoodManager foods = new FoodManager(10);
        final IngredientManager ingredients = new IngredientManager(10);
        final FoodIngredientManager recipes = new FoodIngredientManager(10, foods, ingredients);
        final OrderManager orders = new OrderManager(10);
        final PickupManager pickup = new PickupManager(10);
        final RewardManager rewards = new RewardManager(10);
        final DiscountManager discounts = new DiscountManager(10);
        final Ingredient rice = new Ingredient("I010", "Rice", 10, "kg", 1);
        final HttpClient client = HttpClient.newHttpClient();
        final HttpServer http;
        final String base;

        Fixture() throws Exception {
            users.addLoadedUser(new Customer("U001", "Test Customer", "test@example.com", "test-password", "TEST-CAMPUS"));
            foods.addFood(new Food("F002", "Nasi Lemak", "Test food", "Rice", 7.5, true));
            foods.addFood(new Food("F012", "Iced Milo", "Test drink", "Drinks", 3.5, true));
            ingredients.addIngredient(rice);
            ingredients.addIngredient(new Ingredient("I006", "Milo Powder", 10, "kg", 1));
            recipes.addFoodIngredient(new FoodIngredient("F002", "I010", 0.2));
            recipes.addFoodIngredient(new FoodIngredient("F012", "I006", 0.03));
            pickup.addSlot(new PickupSlot("TEST-SLOT", LocalDate.now().toString(), "12:00-12:15", 10));
            discounts.addDiscount(new Discount("BUNDLE", "Smart Bundle Recommendation", "BUNDLE", 0, null, "F002,F012", 9.5, 0, 0, true));
            ApiServer api = new ApiServer(0, users, foods, ingredients, recipes, orders,
                    new OrderFileManager(file("orders.txt"), file("order_items.txt")), pickup,
                    new PickupFileManager(file("pickup_slots.txt")), rewards,
                    new RewardFileManager(file("rewards.txt")), discounts,
                    new DiscountFileManager(file("discounts.txt")));
            // This dependency normally uses the app working directory. Keep every
            // write, including rollback persistence, inside this fixture's directory.
            Field ingredientFiles = ApiServer.class.getDeclaredField("ingredientFileManager");
            ingredientFiles.setAccessible(true);
            ingredientFiles.set(api, new IngredientFileManager(file("ingredients.txt")));
            Field serverField = ApiServer.class.getDeclaredField("server");
            serverField.setAccessible(true);
            http = (HttpServer) serverField.get(api);
            base = "http://127.0.0.1:" + http.getAddress().getPort();
            api.start();
        }

        String file(String name) { return directory.resolve(name).toString(); }

        HttpResponse<String> get(String path) throws Exception {
            return client.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> order(String id, int quantity, boolean drink, boolean addons) throws Exception {
            String items = "{\"foodId\":\"F002\",\"quantity\":" + quantity
                    + ",\"customizations\":" + (addons ? "{\"ricePortion\":\"extra\"}" : "{}") + "}";
            if (drink) items += ",{\"foodId\":\"F012\",\"quantity\":" + quantity + ",\"customizations\":{}}";
            String body = "{\"orderId\":\"" + id + "\",\"userId\":\"TEST-CAMPUS\",\"pickupSlotId\":\"TEST-SLOT\",\"redeemedPoints\":0,\"items\":[" + items + "]}";
            return client.send(HttpRequest.newBuilder(URI.create(base + "/api/orders"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }

        @Override public void close() throws Exception {
            http.stop(0);
            try (var files = Files.list(directory)) {
                for (Path path : files.toList()) Files.delete(path);
            }
            Files.delete(directory);
        }
    }
}
