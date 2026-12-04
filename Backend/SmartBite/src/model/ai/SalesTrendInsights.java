package model.ai;

import model.food.FoodManager;
import model.order.Order;
import model.order.OrderItem;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public class SalesTrendInsights extends AIRecommendationEngine {

    public SalesTrendInsights() {
        super("Sales Trend Insights");
    }

    @Override
    public String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        if (foodManager.getCount() == 0 || orderManager.getCount() == 0) {
            throw new InsufficientSalesDataException("Insufficient data to analyze category sales trends.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI Canteen Sales Analyst. Analyze the provided pipe-separated (|) canteen order dataset to identify growing or declining food categories.\n");
        sb.append("Rules:\n");
        sb.append("Accurately calculate total revenue (RM) for each Food Category across all valid orders (do NOT include raw IDs like OrderID, UserID, or FoodID in your output).\n");
        sb.append("Consider OrderStatus when reviewing sales (exclude Cancelled orders and briefly note Pending/Confirmed orders).\n");
        sb.append("Put \"Trend Analysis:\" and \"Promotion Recommendation:\" on their own separate lines, and place every sentence on its own new line directly underneath them (one sentence per line, without bullet points). Keep each sentence concise.\n");
        sb.append("Strictly follow the exact Output Format below without any introductory or concluding text.\n");
        sb.append("Output Format:\n");
        sb.append("Highest-Revenue Category: <Category> (RM <Total Revenue>, <Total Units> units)\n");
        sb.append("Trend Analysis:\n");
        sb.append("<Sentence 1: Highest-revenue food category performance>\n");
        sb.append("<Sentence 2: Lowest-performing category comparison>\n");
        sb.append("<Sentence 3: Pending/Confirmed orders note>\n");
        sb.append("Promotion Recommendation:\n");
        sb.append("<Sentence 1: Promotion strategy to sustain growth in the top food category>\n");
        sb.append("<Sentence 2: Cross-category bundle or discount to boost lower-revenue categories>\n\n");
        sb.append("Dataset (FoodName|Category|Qty|Subtotal|OrderStatus):\n");
        for (int o = 0; o < orderManager.getCount(); o++) {
            Order order = orderManager.getOrder(o);
            if (order == null) continue;
            OrderItem[] items = order.getItems();
            for (int j = 0; j < order.getItemCount(); j++) {
                if (items[j] == null || items[j].getFood() == null) continue;
                sb.append(items[j].getFood().getName()).append("|")
                  .append(items[j].getFood().getCategory()).append("|")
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
        String[] categories = new String[foodManager.getCount()];
        int catCount = 0;
        for (int f = 0; f < foodManager.getCount(); f++) {
            String cat = foodManager.getFood(f).getCategory();
            if (findCatIdx(categories, catCount, cat) == -1) {
                categories[catCount++] = cat;
            }
        }

        double[] catRev = new double[catCount];
        int[] catUnits = new int[catCount];
        int pendingOrConfirmed = 0;

        for (int o = 0; o < orderManager.getCount(); o++) {
            Order order = orderManager.getOrder(o);
            if ("Cancelled".equalsIgnoreCase(order.getStatus())) continue;
            if ("Pending".equalsIgnoreCase(order.getStatus()) || "Confirmed".equalsIgnoreCase(order.getStatus())) {
                pendingOrConfirmed++;
            }

            OrderItem[] items = order.getItems();
            for (int j = 0; j < order.getItemCount(); j++) {
                String cat = items[j].getFood().getCategory();
                int idx = findCatIdx(categories, catCount, cat);
                if (idx != -1) {
                    catRev[idx] += items[j].getSubtotal();
                    catUnits[idx] += items[j].getQuantity();
                }
            }
        }

        int topIdx = 0, lowIdx = 0;
        for (int c = 1; c < catCount; c++) {
            if (catRev[c] > catRev[topIdx]) topIdx = c;
            if (catRev[c] < catRev[lowIdx]) lowIdx = c;
        }

        return String.format(
            "Highest-Revenue Category: %s (RM %.2f, %d units)\n" +
            "Trend Analysis:\n" +
            "%s is your highest-revenue category generating RM %.2f across %d units sold.\n" +
            "%s recorded the lowest category revenue at RM %.2f.\n" +
            "All Cancelled orders were excluded, while %d Pending/Confirmed order(s) are included in total revenue.\n" +
            "Promotion Recommendation:\n" +
            "Introduce a combo upgrade for %s dishes to maximize revenue from your strongest category.\n" +
            "Offer a cross-category discount pairing %s items with popular %s meals.",
            categories[topIdx], catRev[topIdx], catUnits[topIdx],
            categories[topIdx], catRev[topIdx], catUnits[topIdx],
            categories[lowIdx], catRev[lowIdx],
            pendingOrConfirmed,
            categories[topIdx],
            categories[lowIdx], categories[topIdx]
        );
    }

    private int findCatIdx(String[] cats, int count, String target) {
        for (int i = 0; i < count; i++) {
            if (cats[i].equalsIgnoreCase(target)) return i;
        }
        return -1;
    }
}