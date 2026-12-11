package model.ai;

import model.food.Food;
import model.food.FoodManager;
import model.inventory.FoodIngredient;
import model.inventory.FoodIngredientManager;
import model.inventory.Ingredient;
import model.inventory.IngredientManager;
import model.order.Order;
import model.order.OrderManager;

/** Answers factual customer questions directly from the current backend data. */
final class CustomerAssistantFacts {
    private CustomerAssistantFacts() { }

    static String replyTo(String question, FoodManager foods, OrderManager orders,
            IngredientManager ingredients, FoodIngredientManager recipes) {
        String normalized = normalize(question);
        if (normalized.matches(".*\\b(ingredients?|recipe|contains?|made of|made from|what is in|what s in)\\b.*")) {
            return ingredientReply(normalized, foods, ingredients, recipes);
        }
        if (normalized.matches(".*\\b(price|cost|how much|priced)\\b.*")) {
            return priceReply(normalized, foods);
        }
        if (normalized.matches(".*\\b(queue|pending|waiting|ahead)\\b.*")
                || normalized.contains("in front")
                || normalized.contains("wait time")
                || normalized.contains("how long do i wait")
                || normalized.matches(".*\\b(how many|number of) orders?\\b.*")) {
            return queueReply(orders);
        }
        return null;
    }

    private static String priceReply(String question, FoodManager foods) {
        if (foods == null || foods.getCount() == 0) {
            return "The live menu is temporarily unavailable. Please check the Food Menu.";
        }
        for (int i = 0; i < foods.getCount(); i++) {
            Food food = foods.getFood(i);
            if (food == null || food.getName() == null) continue;
            String name = normalize(food.getName());
            if (name.isEmpty() || !(" " + question + " ").contains(" " + name + " ")) continue;
            return String.format("%s costs RM %.2f.%s",
                    food.getName(), food.getPrice(),
                    food.isAvailable() ? "" : " It is currently unavailable.");
        }
        return "I couldn't match that item to the live menu. Please use the exact food name shown in the Food Menu.";
    }

    private static String queueReply(OrderManager orders) {
        if (orders == null) {
            return "Live Kitchen Queue:\nQueue information is temporarily unavailable. Please check My Orders for your order status.";
        }
        int pending = 0;
        for (int i = 0; i < orders.getCount(); i++) {
            Order order = orders.getOrder(i);
            if (order == null) continue;
            String status = order.getStatus();
            if ("Pending".equalsIgnoreCase(status)
                    || "Confirmed".equalsIgnoreCase(status)
                    || "Preparing".equalsIgnoreCase(status)) {
                pending++;
            }
        }
        int estimatedMinutes = pending == 0 ? 0 : Math.max(5, pending * 3);
        // This is the kitchen's active workload, not a customer's personal rank.
        return String.format(
                "Live Kitchen Queue:\nThere are currently %d active/pending order(s) in the kitchen queue (estimated wait: ~%d mins).\nYou can check your exact Order ID status in My Orders!",
                pending, estimatedMinutes);
    }

    private static String ingredientReply(String question, FoodManager foods,
            IngredientManager ingredients, FoodIngredientManager recipes) {
        if (foods == null || foods.getCount() == 0) {
            return "Dish Ingredients:\nMenu and ingredient records are currently unavailable. Please check again shortly.";
        }
        // Accept repeated-letter variations such as the user's "me goreng".
        String search = " " + collapseRepeatedLetters(question) + " ";
        StringBuilder reply = new StringBuilder();
        for (int i = 0; i < foods.getCount(); i++) {
            Food food = foods.getFood(i);
            if (food == null || food.getName() == null) continue;
            String name = collapseRepeatedLetters(normalize(food.getName()));
            if (name.isEmpty() || !search.contains(" " + name + " ")) continue;

            if (reply.length() > 0) reply.append("\n\n");
            reply.append(food.getName()).append(" ingredients:\n");
            // Menu descriptions include serving components such as sambal,
            // cucumber and tofu that are not all tracked as stock ingredients.
            String description = food.getDescription();
            if (description != null && !description.trim().isEmpty()) {
                reply.append(description.trim());
                continue;
            }

            String[] names = new String[recipes != null ? recipes.getCount() : 0];
            int nameCount = 0;
            if (recipes != null && ingredients != null) {
                for (int r = 0; r < recipes.getCount(); r++) {
                    FoodIngredient recipe = recipes.getFoodIngredient(r);
                    if (recipe == null || !food.getFoodId().equalsIgnoreCase(recipe.getFoodId())) continue;
                    Ingredient ingredient = ingredients.searchIngredientById(recipe.getIngredientId());
                    if (ingredient != null && ingredient.getName() != null) {
                        boolean exists = false;
                        for (int k = 0; k < nameCount; k++) {
                            if (names[k].equalsIgnoreCase(ingredient.getName())) {
                                exists = true;
                                break;
                            }
                        }
                        if (!exists) {
                            names[nameCount++] = ingredient.getName();
                        }
                    }
                }
            }
            if (nameCount == 0) {
                reply.append("No ingredient details have been added for this dish yet.");
            } else {
                for (int k = 0; k < nameCount; k++) {
                    if (k > 0) reply.append("\n");
                    reply.append("• ").append(names[k]);
                }
            }
        }
        if (reply.length() > 0) return reply.toString();

        StringBuilder examples = new StringBuilder();
        for (int i = 0; i < foods.getCount() && i < 3; i++) {
            Food food = foods.getFood(i);
            if (food == null) continue;
            if (examples.length() > 0) examples.append(", ");
            examples.append(food.getName());
        }
        return "Which dish would you like the ingredients for? Please use a menu name, such as " + examples + ".";
    }

    private static String normalize(String value) {
        return (value == null ? "" : value).toLowerCase()
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private static String collapseRepeatedLetters(String value) {
        return value.replaceAll("(\\p{L})\\1+", "$1");
    }
}