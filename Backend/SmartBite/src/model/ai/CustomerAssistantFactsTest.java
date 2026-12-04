package model.ai;

import com.sun.net.httpserver.HttpServer;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import model.api.ApiServer;
import model.discount.*;
import model.food.*;
import model.inventory.*;
import model.order.*;
import model.pickup.*;
import model.reward.*;
import model.user.*;

/** Run with assertions that throw on failure; no saved application data is used. */
public class CustomerAssistantFactsTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        run("queue questions use live Pending, Confirmed and Preparing orders", () -> {
            Fixture f = new Fixture();
            for (String status : new String[] { "Pending", "Confirmed", "Preparing", "Ready for Pickup", "Completed", "Cancelled" }) {
                f.addOrder(status);
            }
            for (String question : new String[] {
                    "how many order in front of me", "how many pending order in front me",
                    "How many orders are ahead of me?", "What is the kitchen queue?" }) {
                String reply = f.reply(question);
                check(reply.startsWith("Live Kitchen Queue:\n"), reply);
                check(reply.contains("3 active/pending order(s)"), reply);
                check(reply.contains("~9 mins"), reply);
                check(reply.contains("My Orders"), reply);
                check(!reply.contains("ahead"), "Kitchen total must not claim a personal rank");
            }
        });
        run("queue changes immediately when an order is completed", () -> {
            Fixture f = new Fixture();
            Order order = f.addOrder("Pending");
            check(f.reply("pending orders").contains("1 active/pending order(s)"), "Pending order not counted");
            check(f.reply("pending orders").contains("~5 mins"), "Minimum estimate missing");
            order.setStatus("Completed");
            String reply = f.reply("pending orders");
            check(reply.contains("0 active/pending order(s)") && reply.contains("~0 mins"), reply);
        });
        run("missing queue data is reported instead of inventing zero orders", () -> {
            String reply = CustomerAssistantFacts.replyTo("how many orders in front of me", null, null, null, null);
            check(reply.contains("temporarily unavailable"), reply);
            check(!reply.contains("0 active"), reply);
        });
        run("ingredient replies include menu components missing from stock records", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("what is the ingredient of mee goreng");
            for (String name : new String[] { "yellow noodles", "tofu", "egg", "vegetables" }) {
                check(reply.contains(name), reply);
            }
            check(!reply.contains("Milo Powder") && !reply.contains("Cooking Oil"), "Stock records replaced menu details: " + reply);
            check(!reply.contains("Available Menu") && !reply.contains("RM"), reply);
        });
        run("the user's me goreng spelling matches Mee Goreng", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("what is the ingredient of me goreng");
            check(reply.equals(f.reply("What are the ingredients of MEE GORENG?")), reply);
        });
        run("out-of-stock food still has its menu ingredients", () -> {
            Fixture f = new Fixture();
            f.foods.searchFoodById("F004").setStockAvailable(false);
            f.ingredients.searchIngredientById("I004").setQuantity(0);
            check(f.reply("ingredients of mee goreng").contains("tofu"), "Ingredient details vanished with stock");
        });
        run("what is in a drink resolves the drink's own recipe", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("What is in Iced Milo?");
            check(reply.contains("chocolate malt") && reply.contains("ice"), reply);
            check(!reply.contains("Yellow Noodles"), reply);
        });
        run("Nasi Lemak includes sambal, anchovies and peanuts from its own menu description", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("ingredients of nasi lemak");
            for (String ingredient : new String[] { "Coconut rice", "sambal", "egg", "anchovies", "peanuts" }) {
                check(reply.contains(ingredient), reply);
            }
            check(!reply.contains("chicken") && !reply.contains("cucumber"), "Chicken Rice ingredients assigned to Nasi Lemak: " + reply);
        });
        run("Chicken Rice lists roasted chicken, fragrant rice and cucumber", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("ingredient of chicken rice");
            check(reply.contains("roasted chicken") && reply.contains("fragrant rice") && reply.contains("cucumber"), reply);
        });
        run("ingredient replies follow edited descriptions without hardcoded dish lists", () -> {
            Fixture f = new Fixture();
            f.foods.searchFoodById("F004").setDescription("Yellow noodles with tofu, egg and bean sprouts.");
            String reply = f.reply("ingredients of me goreng");
            check(reply.contains("bean sprouts") && !reply.contains("Cooking Oil"), reply);
        });
        run("blank menu descriptions fall back to recorded recipe names", () -> {
            Fixture f = new Fixture();
            f.foods.searchFoodById("F004").setDescription("  ");
            String reply = f.reply("ingredients of mee goreng");
            check(reply.contains("• Yellow Noodles") && reply.contains("• Cooking Oil"), reply);
            f.foods.searchFoodById("F002").setDescription(null);
            check(f.reply("ingredients of nasi lemak").contains("No ingredient details have been added"), "Missing ingredient details were invented");
        });
        run("unknown or unspecified dishes prompt for a menu name", () -> {
            Fixture f = new Fixture();
            check(f.reply("what are the ingredients").startsWith("Which dish"), "Missing clarification");
            check(f.reply("ingredients of pizza").startsWith("Which dish"), "Unknown dish was invented");
        });
        run("multiple named dishes get separate ingredient lists", () -> {
            Fixture f = new Fixture();
            String reply = f.reply("ingredients of mee goreng and iced milo");
            check(reply.contains("Mee Goreng ingredients") && reply.contains("Iced Milo ingredients"), reply);
        });
        run("AiHelper returns factual JSON before its Gemini path", () -> {
            Fixture f = new Fixture();
            String reply = AiHelper.chatWithAssistantJson("ingredients of me goreng", "customer",
                    f.foods, f.orders, f.ingredients, new DiscountManager(5), f.recipes);
            check(reply.startsWith("{\"success\":true,\"reply\":\"Mee Goreng ingredients"), reply);
            check(reply.contains("\\nWok-fried yellow noodles with tofu, egg and vegetables."), "Menu ingredient reply missing: " + reply);
            check(CustomerAssistantFacts.replyTo("recommend a cheap lunch", f.foods, f.orders, f.ingredients, f.recipes) == null,
                    "Food recommendations should keep their existing handling");
        });
        run("the chat HTTP endpoint receives live recipe and order managers", () -> {
            Fixture f = new Fixture();
            f.addOrder("Pending");
            Path dir = Files.createTempDirectory("smartbite-assistant-test-");
            ApiServer api = new ApiServer(0, new UserManager(5), f.foods, f.ingredients,
                    f.recipes, f.orders, new OrderFileManager(dir.resolve("orders").toString(), dir.resolve("items").toString()),
                    new PickupManager(5), new PickupFileManager(dir.resolve("pickup").toString()),
                    new RewardManager(5), new RewardFileManager(dir.resolve("rewards").toString()),
                    new DiscountManager(5), new DiscountFileManager(dir.resolve("discounts").toString()));
            Field field = ApiServer.class.getDeclaredField("server");
            field.setAccessible(true);
            HttpServer http = (HttpServer) field.get(api);
            try {
                http.start();
                HttpClient client = HttpClient.newHttpClient();
                URI uri = URI.create("http://127.0.0.1:" + http.getAddress().getPort() + "/api/ai/chat");
                for (String question : new String[] { "what is the ingredient of me goreng", "how many pending order in front me" }) {
                    String body = "{\"message\":\"" + question + "\",\"role\":\"customer\"}";
                    HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri)
                            .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                            HttpResponse.BodyHandlers.ofString());
                    check(response.statusCode() == 200, response.body());
                    check(response.body().contains(question.contains("ingredient") ? "tofu, egg and vegetables" : "1 active/pending order(s)"), response.body());
                }
            } finally {
                http.stop(0);
                Files.delete(dir);
            }
        });
        System.out.println("All " + passed + " customer assistant regressions passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static void run(String name, Test test) throws Exception {
        test.run();
        passed++;
        System.out.println("PASS: " + name);
    }
    private interface Test { void run() throws Exception; }

    private static class Fixture {
        final FoodManager foods = new FoodManager(10);
        final OrderManager orders = new OrderManager(20);
        final IngredientManager ingredients = new IngredientManager(10);
        final FoodIngredientManager recipes = new FoodIngredientManager(20, foods, ingredients);

        Fixture() throws Exception {
            foods.addFood(new Food("F004", "Mee Goreng", "Wok-fried yellow noodles with tofu, egg and vegetables.", "Noodles", 8, true));
            foods.addFood(new Food("F012", "Iced Milo", "Chilled chocolate malt drink poured over plenty of ice.", "Drinks", 3.5, true));
            foods.addFood(new Food("F002", "Nasi Lemak", "Coconut rice with sambal, egg, anchovies and crunchy peanuts.", "Rice", 7.5, true));
            foods.addFood(new Food("F001", "Chicken Rice", "Tender roasted chicken, fragrant rice and crisp cucumber.", "Rice", 8.9, true));
            String[][] names = { { "I004", "Yellow Noodles" }, { "I012", "Eggs" },
                    { "I014", "Mixed Vegetables" }, { "I015", "Cooking Oil" },
                    { "I006", "Milo Powder" }, { "I009", "Milk" } };
            for (String[] name : names) ingredients.addIngredient(new Ingredient(name[0], name[1], 10, "unit", 1));
            for (String id : new String[] { "I004", "I012", "I014", "I015" }) {
                recipes.addFoodIngredient(new FoodIngredient("F004", id, 1));
            }
            recipes.addFoodIngredient(new FoodIngredient("F012", "I006", 1));
            recipes.addFoodIngredient(new FoodIngredient("F012", "I009", 1));
        }
        Order addOrder(String status) throws Exception {
            Cart cart = new Cart(5);
            cart.addItem(foods.getFood(0), 1, "", 0);
            Order order = orders.createOrder("TEST-" + orders.getCount(), "TEST-USER", cart, "TEST-SLOT");
            order.setStatus(status);
            return order;
        }
        String reply(String question) {
            return CustomerAssistantFacts.replyTo(question, foods, orders, ingredients, recipes);
        }
    }
}
