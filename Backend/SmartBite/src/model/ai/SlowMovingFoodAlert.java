package model.ai;

import model.food.Food;
import model.food.FoodManager;
import model.order.Order;
import model.order.OrderItem;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public class SlowMovingFoodAlert extends AIRecommendationEngine {
    public SlowMovingFoodAlert() {
        super("Slow-Moving Food Alert");
    }

    @Override
    public String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        if (foodManager.getCount() == 0) {
            throw new InsufficientSalesDataException("Menu is empty. Cannot detect slow-moving food items.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI Canteen Sales Analyst. Analyze the provided pipe-separated (|) canteen menu and order dataset to detect slow-moving food items.\n");
        sb.append("Rules:\n");
        sb.append("Accurately calculate total units sold and total revenue (RM) for every FoodItem, including items with zero sales (do NOT include raw IDs like OrderID, UserID, or FoodID in your output).\n");
        sb.append("Consider OrderStatus when reviewing sales (exclude Cancelled orders and briefly note Pending/Confirmed orders).\n");
        sb.append("Put \"Sales Analysis:\" and \"Promotion Recommendation:\" on their own separate lines, and place every sentence on its own new line directly underneath them (one sentence per line, without bullet points). Keep each sentence concise.\n");
        sb.append("Strictly follow the exact Output Format below without any introductory or concluding text.\n");
        sb.append("Output Format:\n");
        sb.append("Best-selling Food: <FoodItem> (<Total Units> units, RM <Total Revenue>)\n");
        sb.append("Lowest-selling Food: <FoodItem> (<Total Units> units, RM <Total Revenue>)\n");
        sb.append("Sales Analysis:\n");
        sb.append("<Sentence 1: Top revenue and unit driver across the menu>\n");
        sb.append("<Sentence 2: Zero-sale or lowest-selling menu items requiring attention>\n");
        sb.append("<Sentence 3: Pending/Confirmed orders note>\n");
        sb.append("Promotion Recommendation:\n");
        sb.append("<Sentence 1: Discount recommendation to boost low-demand items>\n");
        sb.append("<Sentence 2: Menu visibility or combo pairing recommendation>\n\n");
        sb.append("Menu Items:\n");
        for (int f = 0; f < foodManager.getCount(); f++) {
            Food food = foodManager.getFood(f);
            sb.append(food.getName()).append("|").append(food.getCategory()).append("|").append(food.getPrice()).append("\n");
        }
        sb.append("\nOrders (FoodName|Qty|Subtotal|OrderStatus):\n");
        for (int o = 0; o < orderManager.getCount(); o++) {
            Order order = orderManager.getOrder(o);
            if (order == null) continue;
            OrderItem[] items = order.getItems();
            for (int j = 0; j < order.getItemCount(); j++) {
                if (items[j] == null || items[j].getFood() == null) continue;
                sb.append(items[j].getFood().getName()).append("|")
                  .append(items[j].getQuantity()).append("|")
                  .append(items[j].getSubtotal()).append("|")
                  .append(order.getStatus()).append("\n");
            }
        }
        return sb.toString();
    }

    @Override
    public String executeAnalysis(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        String prompt = buildPrompt(foodManager, orderManager, pickupManager);

String aiResponse = callGeminiApi(prompt);
if (aiResponse != null && !aiResponse.isEmpty()) return aiResponse;
        int fCount = foodManager.getCount();
        int[] units = new int[fCount];
        double[] rev = new double[fCount];
        int pendingOrConfirmed = 0;

        for (int o = 0; o < orderManager.getCount(); o++) {
            Order order = orderManager.getOrder(o);
            if ("Cancelled".equalsIgnoreCase(order.getStatus())) continue;
            if ("Pending".equalsIgnoreCase(order.getStatus()) || "Confirmed".equalsIgnoreCase(order.getStatus())) {
                pendingOrConfirmed++;
            }

            OrderItem[] items = order.getItems();
            for (int j = 0; j < order.getItemCount(); j++) {
                String fId = items[j].getFood().getFoodId();
                for (int f = 0; f < fCount; f++) {
                    if (foodManager.getFood(f).getFoodId().equals(fId)) {
                        units[f] += items[j].getQuantity();
                        rev[f] += items[j].getSubtotal();
                        break;
                    }
                }
            }
        }

        int bestIdx = 0, worstIdx = 0, zeroCount = 0;
        for (int f = 0; f < fCount; f++) {
            if (units[f] > units[bestIdx]) bestIdx = f;
            if (units[f] < units[worstIdx]) worstIdx = f;
            if (units[f] == 0) zeroCount++;
        }

        String bestName = foodManager.getFood(bestIdx).getName();
        String worstName = foodManager.getFood(worstIdx).getName();

        return String.format(
            "Best-selling Food: %s (%d units, RM %.2f)\n" +
            "Lowest-selling Food: %s (%d units, RM %.2f)\n" +
            "Sales Analysis:\n" +
            "%s is the top-performing dish with %d units sold generating RM %.2f.\n" +
            "%s has %d units sold, and %d menu item(s) recorded zero sales across valid orders.\n" +
            "Cancelled orders were excluded from demand totals, while %d Pending/Confirmed order(s) are included.\n" +
            "Promotion Recommendation:\n" +
            "Introduce a limited-time 15%% promotional discount on %s to stimulate customer trial.\n" +
            "Feature zero-sale items like %s at the top of the menu or pair them with %s.",
            bestName, units[bestIdx], rev[bestIdx],
            worstName, units[worstIdx], rev[worstIdx],
            bestName, units[bestIdx], rev[bestIdx],
            worstName, units[worstIdx], zeroCount,
            pendingOrConfirmed,
            worstName,
            worstName, bestName
        );
    }
}