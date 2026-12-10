package model.ai;

import model.food.Food;
import model.food.FoodManager;
import model.order.Order;
import model.order.OrderItem;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public class SmartPromotionRecommendation extends AIRecommendationEngine {

    public SmartPromotionRecommendation() {
        super("Smart Promotion Recommendations");
    }

    @Override
    public String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        if (foodManager == null || orderManager == null || foodManager.getCount() == 0 || orderManager.getCount() == 0) {
            throw new InsufficientSalesDataException("Insufficient sales data to generate smart promotions.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI pricing strategist for SmartBite campus food stall.\n");
        sb.append("Generate 3 actionable discount promotions in JSON array format based on sales data.\n");
        sb.append("Required JSON format (strictly 3 objects):\n");
        sb.append("[{\"tag\":\"Food Discount\",\"badge\":\"15% OFF\",\"title\":\"Slow-Moving Food Promotion\",\"description\":\"...\",\"discountType\":\"item\",\"targetFood\":\"...\",\"discountValue\":15,\"minSpend\":0},");
        sb.append("{\"tag\":\"Bundle Deal\",\"badge\":\"RM 1.50 OFF\",\"title\":\"Smart Bundle Recommendation\",\"description\":\"...\",\"discountType\":\"bundle\",\"targetFood\":\"Chicken Noodle Soup + Curry Puff\",\"discountValue\":1.50,\"minSpend\":0},");
        sb.append("{\"tag\":\"Order Discount\",\"badge\":\"10% OFF\",\"title\":\"Order Value Promotion\",\"description\":\"...\",\"discountType\":\"percentage\",\"targetFood\":\"ALL\",\"discountValue\":10,\"minSpend\":20}]\n");
        sb.append("Return ONLY the JSON array. Do not use Markdown code fences or extra explanations.\n");
        sb.append("IMPORTANT BUNDLE RULES:\n");
        sb.append("1. Every bundle promotion MUST contain exactly TWO food names in targetFood.\n");
        sb.append("2. Separate the two names using ' + '.\n");
        sb.append("3. Use exact food names from the Menu provided below.\n");
        sb.append("4. Both foods must exist in the menu and be available.\n");
        sb.append("5. Never return only one food name for a bundle.\n");
        sb.append("\nMenu (FoodName|Price|Available):\n");
        for (int f = 0; f < foodManager.getCount(); f++) {
            Food food = foodManager.getFood(f);
            if (food != null) {
                sb.append(food.getName()).append("|")
                  .append(food.getPrice()).append("|")
                  .append(food.isAvailable()).append("\n");
            }
        }

        sb.append("\nOrders (OrderID|FoodName|Qty|Subtotal|Status):\n");
        for (int i = 0; i < orderManager.getCount(); i++) {
            Order o = orderManager.getOrder(i);
            if (o == null) continue;
            OrderItem[] items = o.getItems();
            for (int j = 0; j < o.getItemCount(); j++) {
                if (items[j] == null || items[j].getFood() == null) continue;
                sb.append(o.getOrderId()).append("|")
                  .append(items[j].getFood().getName()).append("|")
                  .append(items[j].getQuantity()).append("|")
                  .append(items[j].getSubtotal()).append("|")
                  .append(o.getStatus()).append("\n");
            }
        }
        return sb.toString();
    }

    @Override
    public String executeAnalysis(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        String prompt = buildPrompt(foodManager, orderManager, pickupManager);

        // Call Gemini API first; fallback to local statistical analysis if unavailable
        
    String aiResponse = callGeminiApi(prompt);

         if (aiResponse != null && !aiResponse.trim().isEmpty()) {

    String cleaned = aiResponse.trim();

          // Remove optional Markdown code fences.
           cleaned = cleaned.replaceFirst(
                   "^```(?:json)?\\s*", "");

         cleaned = cleaned.replaceFirst(
                 "\\s*```$", "");

         // Extract the JSON array.
         int start = cleaned.indexOf("[");
         int end = cleaned.lastIndexOf("]");

         if (start >= 0 && end > start) {

             String jsonArray = cleaned.substring(
                     start, end + 1);

             System.out.println(
                     "Gemini AI promotions generated successfully.");

             return jsonArray;
         }
     }

          System.err.println(
              "Gemini did not return valid promotion JSON. "
             + "Using local fallback.");


        int fCount = foodManager.getCount();
        int[] soldQty = new int[fCount];
        int[][] pairCount = new int[fCount][fCount];
        double totalValidRev = 0.0;
        int validOrderCount = 0;

        for (int i = 0; i < orderManager.getCount(); i++) {
            Order o = orderManager.getOrder(i);
            if ("Cancelled".equalsIgnoreCase(o.getStatus())) {
                continue;
            }

            validOrderCount++;
            totalValidRev += o.getTotalAmount();

            OrderItem[] items = o.getItems();
            if (items == null) {
                continue;
            }

            boolean[] inOrder = new boolean[fCount];
            for (int j = 0; j < o.getItemCount(); j++) {
                if (items[j] == null || items[j].getFood() == null) {
                    continue;
                }
                int idx = findFoodIndex(foodManager, items[j].getFood().getFoodId());
                if (idx != -1) {
                    soldQty[idx] += items[j].getQuantity();
                    inOrder[idx] = true;
                }
            }

            for (int a = 0; a < fCount; a++) {
                if (!inOrder[a]) {
                    continue;
                }
                for (int b = a + 1; b < fCount; b++) {
                    if (inOrder[b]) {
                        pairCount[a][b]++;
                    }
                }
            }
        }

        if (validOrderCount == 0) {
            throw new InsufficientSalesDataException("No active orders found to compute smart promotions.");
        }

        // 1. Find the lowest-selling available item (Slow-Moving Food Promotion)
        int slowIdx = 0;
        int minQty = Integer.MAX_VALUE;
        for (int i = 0; i < fCount; i++) {
            Food f = foodManager.getFood(i);
            if (f != null && f.isAvailable() && soldQty[i] < minQty) {
                minQty = soldQty[i];
                slowIdx = i;
            }
        }
        String slowFoodName = foodManager.getFood(slowIdx).getName();

        // 2. Find the most frequently co-ordered pair (Smart Bundle Recommendation)
        int bestA = 0;
        int bestB = (fCount > 1) ? 1 : 0;
        int maxPair = -1;
        for (int a = 0; a < fCount; a++) {
            for (int b = a + 1; b < fCount; b++) {
                if (pairCount[a][b] > maxPair) {
                    maxPair = pairCount[a][b];
                    bestA = a;
                    bestB = b;
                }
            }
        }
        String foodA = foodManager.getFood(bestA).getName();
        String foodB = foodManager.getFood(bestB).getName();
        double bundleDiscount = Math.round((foodManager.getFood(bestA).getPrice() + foodManager.getFood(bestB).getPrice()) * 0.10 * 10.0) / 10.0;
        if (bundleDiscount < 0.50) {
            bundleDiscount = 1.00;
        }

        // 3. Calculate minimum spend threshold from average order value (Order Value Promotion)
        double avgOrder = totalValidRev / validOrderCount;
        double minSpendThreshold = Math.ceil((avgOrder * 1.4) / 5.0) * 5.0;
        if (minSpendThreshold < 15.0) {
            minSpendThreshold = 15.0;
        }

        // Build pure JSON array for the 3 promotion cards
        StringBuilder json = new StringBuilder();
        json.append("[");
        json.append(String.format(
            "{\"tag\":\"Food Discount\",\"badge\":\"15%% OFF\",\"title\":\"Slow-Moving Food Promotion\",\"description\":\"Encourage more customers to purchase %s (currently only %d sold).\",\"suggestion\":\"Run a 15%% trial discount during peak lunch hours to boost initial item awareness.\",\"discountType\":\"item\",\"targetFood\":\"%s\",\"discountValue\":15,\"minSpend\":0},",
            escape(slowFoodName), minQty, escape(slowFoodName)
        ));
        json.append(String.format(
            "{\"tag\":\"Bundle Deal\",\"badge\":\"RM %.2f OFF\",\"title\":\"Smart Bundle Recommendation\",\"description\":\"Combine %s and %s into one attractive bundle.\",\"suggestion\":\"Pair your most co-ordered food and drink items to increase multi-item checkouts.\",\"discountType\":\"bundle\",\"targetFood\":\"%s + %s\",\"discountValue\":%.2f,\"minSpend\":0},",
            bundleDiscount, escape(foodA), escape(foodB), escape(foodA), escape(foodB), bundleDiscount
        ));
        json.append(String.format(
            "{\"tag\":\"Order Discount\",\"badge\":\"10%% OFF\",\"title\":\"Order Value Promotion\",\"description\":\"Give customers a discount when they spend at least RM %.0f.\",\"suggestion\":\"Set the threshold just above your average order value to encourage add-on purchases.\",\"discountType\":\"percentage\",\"targetFood\":\"ALL\",\"discountValue\":10,\"minSpend\":%.2f}",
            minSpendThreshold, minSpendThreshold
        ));
        json.append("]");

        return json.toString();
    }

    private int findFoodIndex(FoodManager fm, String foodId) {
        if (foodId == null) {
            return -1;
        }
        for (int i = 0; i < fm.getCount(); i++) {
            Food f = fm.getFood(i);
            if (f != null && foodId.equalsIgnoreCase(f.getFoodId())) {
                return i;
            }
        }
        return -1;
    }

    private String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}