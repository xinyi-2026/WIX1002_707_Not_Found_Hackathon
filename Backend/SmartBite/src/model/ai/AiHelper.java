
package model.ai;

import java.io.*;
import model.food.FoodManager;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public class AiHelper {

    private static final String INSIGHTS_FILE = "ai_insights.txt";

   private static boolean isAvailableForCombo(
            model.food.Food food,
            model.inventory.FoodIngredientManager foodIngredientManager) {
        if (food == null || !food.isManualAvailable() || !food.isAvailable()) {
            return false;
        }

        if (foodIngredientManager == null) {
            return food.isStockAvailable();
        }

        try {
            return foodIngredientManager.hasEnoughIngredients(food.getFoodId(), 1);
        } catch (model.exceptions.InvalidFoodException |
                 model.exceptions.InvalidIngredientException e) {
            return food.isStockAvailable();
        }
    }

    private static String formatComboItem(model.food.Food food,
                                          double finalPrice,
                                          double discountPercent) {
        if (discountPercent > 0) {
            return String.format("- %s (RM %.2f with %.0f%% OFF = RM %.2f)",
                    food.getName(), food.getPrice(), discountPercent, finalPrice);
        }
        return String.format("- %s (RM %.2f)", food.getName(), finalPrice);
    }

    public static String getSalesInsightsJson(FoodManager foodManager,
                                              OrderManager orderManager,
                                              PickupManager pickupManager) {
        AIRecommendationEngine[] engines = new AIRecommendationEngine[4];
        engines[0] = new SmartBundleRecommendation();
        engines[1] = new HappyHourOpportunity();
        engines[2] = new SlowMovingFoodAlert();
        engines[3] = new SalesTrendInsights();

        String[] results = new String[4];

        try (PrintWriter writer = new PrintWriter(new FileWriter(INSIGHTS_FILE))) {
            for (int i = 0; i < engines.length; i++) {
                try {
                    results[i] = engines[i].executeAnalysis(foodManager, orderManager, pickupManager);
                } catch (InsufficientSalesDataException e) {
                    results[i] = "Data Notice: " + e.getMessage();
                }
                writer.println("=== " + engines[i].getInsightTitle() + " ===");
                writer.println(results[i]);
                writer.println();
            }
        } catch (IOException e) {
            System.err.println("Failed to save ai_insights.txt: " + e.getMessage());
        }

        return String.format(
            "{\"success\":true,\"bundle\":\"%s\",\"happyHour\":\"%s\",\"slowMoving\":\"%s\",\"salesTrend\":\"%s\"}",
            escapeJson(results[0]),
            escapeJson(results[1]),
            escapeJson(results[2]),
            escapeJson(results[3])
        );
    }

    public static String loadSavedInsights() {
        File file = new File(INSIGHTS_FILE);
        if (!file.exists()) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (IOException e) {
            System.err.println("Failed to read ai_insights.txt: " + e.getMessage());
        }
        return sb.toString();
    }

    public static String getSmartPromotionsJson() {
        return "{\"success\":true,\"promotions\":[]}";
    }

    public static String chatWithSellerAssistant(String question) {
        return "Based on current canteen sales, Chicken Rice and Nasi Ayam Penyet are your top performers.";
    }
    public static String chatWithAssistantJson(
            String question,
            String role,
            model.food.FoodManager foodManager,
            model.order.OrderManager orderManager,
            model.inventory.IngredientManager ingredientManager,
            model.discount.DiscountManager discountManager) {
        return chatWithAssistantJson(question, role, foodManager, orderManager,
                ingredientManager, discountManager, null);
    }

    public static String chatWithAssistantJson(
            String question,
            String role,
            model.food.FoodManager foodManager,
            model.order.OrderManager orderManager,
            model.inventory.IngredientManager ingredientManager,
            model.discount.DiscountManager discountManager,
            model.inventory.FoodIngredientManager foodIngredientManager) {

        String q = (question == null) ? "" : question.trim();
        if (q.isEmpty()) {
            return "{\"success\":false,\"reply\":\"Please enter a question.\"}";
        }

        String customerQuestionLower = q.toLowerCase();
        boolean isCustomerRankedComboQuestion = !"owner".equalsIgnoreCase(role)
                && (customerQuestionLower.contains("combo")
                    || customerQuestionLower.contains("set meal")
                    || customerQuestionLower.contains("bundle"))
                && (customerQuestionLower.contains("cheap")
                    || customerQuestionLower.contains("lowest")
                    || customerQuestionLower.contains("affordable")
                    || customerQuestionLower.contains("expensive")
                    || customerQuestionLower.contains("priciest")
                    || customerQuestionLower.contains("highest"));
        boolean wantsCheapestCombo = customerQuestionLower.contains("cheap")
                || customerQuestionLower.contains("lowest")
                || customerQuestionLower.contains("affordable");
        boolean wantsMostExpensiveCombo = customerQuestionLower.contains("expensive")
                || customerQuestionLower.contains("priciest")
                || customerQuestionLower.contains("highest");

        // Queue and recipe facts must not depend on a generated Gemini answer.
        if (!"owner".equalsIgnoreCase(role)) {
            String factualReply = CustomerAssistantFacts.replyTo(q, foodManager,
                    orderManager, ingredientManager, foodIngredientManager);
            if (factualReply != null) {
                return "{\"success\":true,\"reply\":\"" + escapeJson(factualReply) + "\"}";
            }
        }

        // 1. Gather real-time stall statistics from Java managers
        int totalOrders = 0;
        int completedOrders = 0;
        int pendingOrders = 0;
        double totalRevenue = 0.0;

        if (orderManager != null) {
            totalOrders = orderManager.getCount();
            for (int i = 0; i < totalOrders; i++) {
                model.order.Order o = orderManager.getOrder(i);
                if (o == null) continue;
                String status = o.getStatus() == null ? "" : o.getStatus();
                if ("Completed".equalsIgnoreCase(status)) {
                    completedOrders++;
                    totalRevenue += o.getTotalAmount();
                } else if (!"Cancelled".equalsIgnoreCase(status)) {
                    pendingOrders++;
                }
            }
        }

        StringBuilder lowStockList = new StringBuilder();
        int lowStockCount = 0;
        if (ingredientManager != null) {
            for (int i = 0; i < ingredientManager.getCount(); i++) {
                model.inventory.Ingredient ing = ingredientManager.getIngredient(i);
                if (ing != null && ing.getQuantity() <= ing.getReorderLevel()) {
                    lowStockCount++;
                    lowStockList.append(String.format("- %s: %.2f %s (Reorder at %.2f)\n",
                            ing.getName(), ing.getQuantity(), ing.getUnit(), ing.getReorderLevel()));
                }
            }
        }
        
        StringBuilder drinkMenuList = new StringBuilder();

        StringBuilder menuList = new StringBuilder();
        if (foodManager != null) {
            for (int i = 0; i < foodManager.getCount(); i++) {
                model.food.Food f = foodManager.getFood(i);
                if (f != null) {
                    menuList.append(String.format("- %s (%s): RM %.2f [%s]\n",
                            f.getName(), f.getCategory(), f.getPrice(),
                            f.isAvailable() ? "Available" : "Unavailable"));
                    
          String foodName = f.getName() == null
        ? "" : f.getName().toLowerCase();

String category = f.getCategory() == null
        ? "" : f.getCategory().toLowerCase();

boolean isDrink =
        category.contains("drink") ||
        category.contains("beverage") ||
        foodName.contains("milo") ||
        foodName.contains("coffee") ||
        foodName.contains("juice") ||
        foodName.contains("water") ||
        foodName.contains("smoothie") ||
        foodName.contains("latte") ||
        foodName.contains("milk") ||
        foodName.contains("tea ");          
if (isDrink) {
    drinkMenuList.append(String.format(
        "- %s | Category: %s | Price: RM %.2f | Available: %s\n",
        f.getName(),
        f.getCategory(),
        f.getPrice(),
        f.isAvailable() ? "Yes" : "No"
    ));
}
                }
            }
        }

        
         int activePromos = 0;
         StringBuilder promoList = new StringBuilder();

         // Read the current backend DiscountManager.
         if (discountManager != null) {

            for (int i = 0; i < discountManager.getCount(); i++) {

                  model.discount.Discount discount =
                     discountManager.getDiscountByIndex(i);

                 if (discount == null ||
                     !discount.isActiveOn(
                         java.time.LocalDate.now())) {
            continue;
        }

         activePromos++;

         promoList.append("- ")
                 .append(discount.getName());

         if (discount.getType().equalsIgnoreCase("ITEM")
                 || discount.getType().equalsIgnoreCase("ORDER")) {

             promoList.append(" (")
                     .append(discount.getDiscountValue())
                     .append("% OFF)");

         } else if (discount.getType().equalsIgnoreCase("FIXED")) {

             promoList.append(" (RM ")
                     .append(discount.getDiscountValue())
                     .append(" OFF)");
         }

         promoList.append("\n");
        }
    }

    // Pre-calculate exact Top 3 Cheapest (lowest to highest) & Most Expensive combos
        StringBuilder precomputedCombos = new StringBuilder();
        String exactComboReply = null;
        if (!"owner".equalsIgnoreCase(role) && foodManager != null) {
            int maxF = foodManager.getCount();
            model.food.Food[] mains = new model.food.Food[maxF];
            double[] mainPrices = new double[maxF];
            double[] mainDiscounts = new double[maxF];
            int mainCnt = 0;

            model.food.Food[] snacks = new model.food.Food[maxF];
            double[] snackPrices = new double[maxF];
            double[] snackDiscounts = new double[maxF];
            int snackCnt = 0;

            model.food.Food[] drinks = new model.food.Food[maxF];
            double[] drinkPrices = new double[maxF];
            double[] drinkDiscounts = new double[maxF];
            int drinkCnt = 0;

            for (int i = 0; i < maxF; i++) {
                model.food.Food f = foodManager.getFood(i);
                if (!isAvailableForCombo(f, foodIngredientManager)) continue;

                double bestItemDiscountPercent = 0.0;
                if (discountManager != null) {
                    for (int dIdx = 0; dIdx < discountManager.getCount(); dIdx++) {
                        model.discount.Discount d = discountManager.getDiscountByIndex(dIdx);
                        if (d != null && d.isActiveOn(java.time.LocalDate.now())
                                && "ITEM".equalsIgnoreCase(d.getType())
                                && ("ALL".equalsIgnoreCase(d.getFoodId())
                                    || (d.getFoodId() != null
                                        && d.getFoodId().equalsIgnoreCase(f.getFoodId())))) {
                            bestItemDiscountPercent = Math.max(
                                    bestItemDiscountPercent, d.getDiscountValue());
                        }
                    }
                }
                double finalPrice = Math.round(f.getPrice()
                        * (1.0 - bestItemDiscountPercent / 100.0) * 100.0) / 100.0;

                String c = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                if (c.contains("rice") || c.contains("noodle")) {
                    mains[mainCnt] = f;
                    mainPrices[mainCnt] = finalPrice;
                    mainDiscounts[mainCnt++] = bestItemDiscountPercent;
                } else if (c.contains("snack")) {
                    snacks[snackCnt] = f;
                    snackPrices[snackCnt] = finalPrice;
                    snackDiscounts[snackCnt++] = bestItemDiscountPercent;
                } else if (c.contains("drink") || c.contains("beverage")) {
                    drinks[drinkCnt] = f;
                    drinkPrices[drinkCnt] = finalPrice;
                    drinkDiscounts[drinkCnt++] = bestItemDiscountPercent;
                }
            }

           int maxCombos = Math.max(1, (mainCnt + snackCnt) * Math.max(drinkCnt + snackCnt, 1) * Math.max(snackCnt, 1));
String[] comboDesc = new String[maxCombos];
double[] comboTotals = new double[maxCombos];
int totalCombos = 0;

if (mainCnt > 0 && drinkCnt > 0) {
    for (int m = 0; m < mainCnt && totalCombos < maxCombos; m++) {
        for (int d = 0; d < drinkCnt && totalCombos < maxCombos; d++) {
            if (snackCnt > 0) {
                for (int s = 0; s < snackCnt && totalCombos < maxCombos; s++) {
                    double sum = Math.round((mainPrices[m] + snackPrices[s] + drinkPrices[d]) * 100.0) / 100.0;
                    comboDesc[totalCombos] = formatComboItem(mains[m], mainPrices[m], mainDiscounts[m])
                            + "\n" + formatComboItem(snacks[s], snackPrices[s], snackDiscounts[s])
                            + "\n" + formatComboItem(drinks[d], drinkPrices[d], drinkDiscounts[d]);
                    comboTotals[totalCombos++] = sum;
                }
            } else {
                double sum = Math.round((mainPrices[m] + drinkPrices[d]) * 100.0) / 100.0;
                comboDesc[totalCombos] = formatComboItem(mains[m], mainPrices[m], mainDiscounts[m])
                        + "\n" + formatComboItem(drinks[d], drinkPrices[d], drinkDiscounts[d]);
                comboTotals[totalCombos++] = sum;
            }
        }
    }
// If there are no available drinks, still build combos from a main and a snack.
} else if (mainCnt > 0 && snackCnt > 0) {
    for (int m = 0; m < mainCnt && totalCombos < maxCombos; m++) {
        for (int s = 0; s < snackCnt && totalCombos < maxCombos; s++) {
            double sum = Math.round((mainPrices[m] + snackPrices[s]) * 100.0) / 100.0;
            comboDesc[totalCombos] = formatComboItem(mains[m], mainPrices[m], mainDiscounts[m])
                    + "\n" + formatComboItem(snacks[s], snackPrices[s], snackDiscounts[s]);
            comboTotals[totalCombos++] = sum;
        }
    }
} else if (snackCnt > 0 && drinkCnt > 0) {
    for (int s = 0; s < snackCnt && totalCombos < maxCombos; s++) {
        for (int d = 0; d < drinkCnt && totalCombos < maxCombos; d++) {
            double sum = Math.round((snackPrices[s] + drinkPrices[d]) * 100.0) / 100.0;
            comboDesc[totalCombos] = formatComboItem(snacks[s], snackPrices[s], snackDiscounts[s])
                    + "\n" + formatComboItem(drinks[d], drinkPrices[d], drinkDiscounts[d]);
            comboTotals[totalCombos++] = sum;
        }
    }
}

            // Bubble sort all combos from lowest to highest total price
            for (int i = 0; i < totalCombos - 1; i++) {
                for (int j = 0; j < totalCombos - 1 - i; j++) {
                    if (comboTotals[j] > comboTotals[j + 1]) {
                        double tmpT = comboTotals[j];
                        comboTotals[j] = comboTotals[j + 1];
                        comboTotals[j + 1] = tmpT;

                        String tmpD = comboDesc[j];
                        comboDesc[j] = comboDesc[j + 1];
                        comboDesc[j + 1] = tmpD;
                    }
                }
            }

            if (totalCombos > 0) {
                precomputedCombos.append("Exact Cheapest Combos (Ranked Lowest to Highest):\n");
                int topN = Math.min(3, totalCombos);
                for (int i = 0; i < topN; i++) {
                    precomputedCombos.append(String.format("%d. Total = RM %.2f: %s\n", i + 1, comboTotals[i], comboDesc[i]));
                }
                precomputedCombos.append("Exact Most Expensive Combos (Ranked Highest to Lowest):\n");
                for (int i = 0; i < topN; i++) {
                    int comboIndex = totalCombos - 1 - i;
                    precomputedCombos.append(String.format("%d. Total = RM %.2f: %s\n",
                            i + 1, comboTotals[comboIndex], comboDesc[comboIndex]));
                }

                if (isCustomerRankedComboQuestion) {
                    boolean wantsBothRankings = wantsCheapestCombo && wantsMostExpensiveCombo;
                    String intro = wantsBothRankings
                            ? "Here are the most affordable and most expensive combos available at current prices (active item discounts included):\n"
                            : wantsCheapestCombo
                                    ? "Here are the most affordable combos available at current prices (active item discounts included):\n"
                                    : "Here are the most expensive combos available at current prices (active item discounts included):\n";
                    StringBuilder exactReply = new StringBuilder(intro);
                    int rankedCount = Math.min(3, totalCombos);
                    if (wantsCheapestCombo) {
                        exactReply.append("\nCheapest Combos (lowest to highest):\n");
                        for (int i = 0; i < rankedCount; i++) {
                            exactReply.append(String.format("%d. Cheapest Combo (RM %.2f):\n%s\n",
                                    i + 1, comboTotals[i], comboDesc[i]));
                        }
                    }
                    if (wantsMostExpensiveCombo) {
                        exactReply.append("\nMost Expensive Combos (highest to lowest):\n");
                        for (int i = 0; i < rankedCount; i++) {
                            int comboIndex = totalCombos - 1 - i;
                            exactReply.append(String.format("%d. Most Expensive Combo (RM %.2f):\n%s\n",
                                    i + 1, comboTotals[comboIndex], comboDesc[comboIndex]));
                        }
                    }
                    exactComboReply = exactReply.toString().trim();
                }
            }
        }

        if (isCustomerRankedComboQuestion && exactComboReply == null) {
            exactComboReply = "There are not enough currently available menu items to build a combo.";
        }
        
        
String ownerQuestionLower = q.toLowerCase();

boolean ownerHasKnownIntent =
        "owner".equalsIgnoreCase(role) && (
            ownerQuestionLower.contains("today") ||
            ownerQuestionLower.contains("week") ||
            ownerQuestionLower.contains("month") ||
            ownerQuestionLower.contains("best") ||
            ownerQuestionLower.contains("top") ||
            ownerQuestionLower.contains("popular") ||
            ownerQuestionLower.contains("rank") ||
            ownerQuestionLower.contains("slow") ||
            ownerQuestionLower.contains("worst") ||
            ownerQuestionLower.contains("least") ||
            ownerQuestionLower.contains("lowest") ||
            ownerQuestionLower.contains("zero sales") ||
            ownerQuestionLower.contains("not selling") ||
            ownerQuestionLower.contains("stock") ||
            ownerQuestionLower.contains("inventory") ||
            ownerQuestionLower.contains("ingredient") ||
            ownerQuestionLower.contains("restock") ||
            ownerQuestionLower.contains("peak") ||
            ownerQuestionLower.contains("busy") ||
            ownerQuestionLower.contains("hour") ||
            ownerQuestionLower.contains("quiet") ||
            ownerQuestionLower.contains("promo") ||
            ownerQuestionLower.contains("discount") ||
            
            ownerQuestionLower.contains("order") ||
            ownerQuestionLower.contains("queue") ||
            ownerQuestionLower.contains("pending") ||
            ownerQuestionLower.contains("sales") ||
            ownerQuestionLower.contains("revenue") ||
            ownerQuestionLower.contains("earn") ||
            ownerQuestionLower.contains("money") ||
            ownerQuestionLower.contains("menu") ||
            ownerQuestionLower.contains("drink") ||
            ownerQuestionLower.contains("beverage") ||
            ownerQuestionLower.contains("available")
        );

        // 2. Try calling Gemini API if config.txt has an API key
        try {
            String apiKey = loadGeminiApiKey();
            if (apiKey != null && !apiKey.isEmpty()
        && !ownerHasKnownIntent) {
                String systemContext = "owner".equalsIgnoreCase(role)
                    ? "You are SmartBite Business Assistant for a university canteen stall owner in Malaysia (currency RM). Answer concisely and practically in plain text (no markdown bold/asterisks) using this live stall data:\n"
  + String.format("Orders: %d total (%d completed, %d active/pending), Completed Revenue: RM %.2f\n",
                  totalOrders, completedOrders, pendingOrders, totalRevenue)
  + "Low/Out-of-Stock Ingredients:\n" + (lowStockCount > 0 ? lowStockList : "All ingredients sufficient.\n")
  + "Active Promotions:\n" + (activePromos > 0 ? promoList : "None.\n")
  + "Menu:\n" + menuList
  + "\nDRINK MENU (items identified by the Java backend):\n"
  + (drinkMenuList.length() > 0
          ? drinkMenuList.toString()
          : "No drinks detected in the menu.\n")
  + "\nWhen the owner asks about drinks or beverages, use the DRINK MENU above.\n"
  + "Recommend only available drinks.\n"
  : "You are SmartBite Customer Assistant for university students in Malaysia (currency RM). Answer the user's actual question directly and concisely in plain text. Use ONLY the live backend data below.\\n"
   + "LIVE MENU AND EXACT PRICES (authoritative):\\n" + menuList
   + "ACTIVE PROMOTIONS:\\n" + (activePromos > 0 ? promoList : "None.\\n")
   + "Never guess, invent, or change a food price. If an item is unavailable, clearly say it is unavailable and do not recommend it. Recommend only items marked Available. Do not claim a promotion exists unless it appears above.\\n"
   + "For ranked combos, use only exact pre-calculated totals generated by the Java backend; never invent totals.\\n";

                String aiReply = callGeminiQuickChat(apiKey, systemContext + "\nUser Question: " + q);
                if (aiReply != null && !aiReply.trim().isEmpty()) {
                    if (exactComboReply != null) {
                        return "{\"success\":true,\"reply\":\"" + escapeJson(exactComboReply) + "\"}";
                    }
                    return "{\"success\":true,\"reply\":\"" + escapeJson(aiReply.trim()) + "\"}";
                }
            }
        } catch (Exception e) {
            System.err.println("Gemini Chat fallback triggered: " + e.getMessage());
        }

        if (exactComboReply != null) {
            return "{\"success\":true,\"reply\":\"" + escapeJson(exactComboReply) + "\"}";
        }

        // 3. Enhanced Offline Data-Driven Smart Engine (Zero external API needed)
        String topFoodName = "N/A";
        int topFoodQty = 0;
        String slowFoodName = "N/A";
        int slowFoodQty = Integer.MAX_VALUE;

        if (foodManager != null && foodManager.getCount() > 0) {
            int fCount = foodManager.getCount();
            int[] soldCounts = new int[fCount];

            if (orderManager != null) {
                for (int i = 0; i < orderManager.getCount(); i++) {
                    model.order.Order o = orderManager.getOrder(i);
                    if (o == null || "Cancelled".equalsIgnoreCase(o.getStatus())) continue;
                    model.order.OrderItem[] items = o.getItems();
                    for (int j = 0; j < o.getItemCount(); j++) {
                        if (items[j] == null || items[j].getFood() == null) continue;
                        String fId = items[j].getFood().getFoodId();
                        for (int k = 0; k < fCount; k++) {
                            model.food.Food f = foodManager.getFood(k);
                            if (f != null && f.getFoodId().equalsIgnoreCase(fId)) {
                                soldCounts[k] += items[j].getQuantity();
                                break;
                            }
                        }
                    }
                }
            }

            for (int k = 0; k < fCount; k++) {
                model.food.Food f = foodManager.getFood(k);
                if (f == null) continue;
                if (soldCounts[k] > topFoodQty) {
                    topFoodQty = soldCounts[k];
                    topFoodName = f.getName();
                }
                if (soldCounts[k] < slowFoodQty) {
                    slowFoodQty = soldCounts[k];
                    slowFoodName = f.getName();
                }
            }
        }
        if (slowFoodQty == Integer.MAX_VALUE) slowFoodQty = 0;

        String lower = q.toLowerCase();
        String reply;

        if ("owner".equalsIgnoreCase(role)) {
            int fCount = (foodManager != null) ? foodManager.getCount() : 0;
            model.food.Food[] sortedFoods = new model.food.Food[fCount];
            int[] sortedUnits = new int[fCount];
            double[] sortedRev = new double[fCount];
            int validFoodCount = 0;

            // 1. Collect actual units sold and revenue per dish using primitive arrays
            if (foodManager != null) {
                for (int k = 0; k < fCount; k++) {
                    model.food.Food f = foodManager.getFood(k);
                    if (f == null) continue;
                    sortedFoods[validFoodCount] = f;
                    int units = 0;
                    double rev = 0.0;

                    if (orderManager != null) {
                        for (int i = 0; i < orderManager.getCount(); i++) {
                            model.order.Order o = orderManager.getOrder(i);
                            if (o == null || "Cancelled".equalsIgnoreCase(o.getStatus())) continue;
                            model.order.OrderItem[] items = o.getItems();
                            for (int j = 0; j < o.getItemCount(); j++) {
                                if (items[j] != null && items[j].getFood() != null
                                        && f.getFoodId().equalsIgnoreCase(items[j].getFood().getFoodId())) {
                                    units += items[j].getQuantity();
                                    rev += items[j].getSubtotal();
                                }
                            }
                        }
                    }
                    sortedUnits[validFoodCount] = units;
                    sortedRev[validFoodCount] = rev;
                    validFoodCount++;
                }
            }

            // 2. Bubble sort dishes by units sold descending (tie-breaker: revenue descending)
            for (int i = 0; i < validFoodCount - 1; i++) {
                for (int j = 0; j < validFoodCount - 1 - i; j++) {
                    boolean needSwap = (sortedUnits[j] < sortedUnits[j + 1])
                            || (sortedUnits[j] == sortedUnits[j + 1] && sortedRev[j] < sortedRev[j + 1]);
                    if (needSwap) {
                        model.food.Food tmpF = sortedFoods[j];
                        sortedFoods[j] = sortedFoods[j + 1];
                        sortedFoods[j + 1] = tmpF;

                        int tmpU = sortedUnits[j];
                        sortedUnits[j] = sortedUnits[j + 1];
                        sortedUnits[j + 1] = tmpU;

                        double tmpR = sortedRev[j];
                        sortedRev[j] = sortedRev[j + 1];
                        sortedRev[j + 1] = tmpR;
                    }
                }
            }

            // 3. Intent detection across time ranges, rankings, inventory, peak hours, and promotions
            boolean asksToday = lower.contains("today");
            boolean asksWeek = lower.contains("week");
            boolean asksMonth = lower.contains("month");
            boolean asksBest = lower.contains("best") || lower.contains("top") || lower.contains("popular") || lower.contains("rank");
            boolean asksSlow = lower.contains("slow") || lower.contains("worst") || lower.contains("least")
                    || lower.contains("lowest") || lower.contains("zero") || lower.contains("not selling");
            boolean asksStock = lower.contains("stock") || lower.contains("inventory") || lower.contains("ingredient") || lower.contains("restock");
            boolean asksPeak = lower.contains("peak") || lower.contains("busy") || lower.contains("busiest")
                    || lower.contains("hour") || lower.contains("quiet") || lower.contains("off-peak") || lower.contains("off peak");
            boolean asksPromo = lower.contains("promo") || lower.contains("discount") || lower.contains("strategy") || lower.contains("suggest");
            boolean asksOrder = lower.contains("order") || lower.contains("queue") || lower.contains("pending");
            boolean asksSale = lower.contains("sale") || lower.contains("revenue") || lower.contains("earn") || lower.contains("money");
            boolean asksMenu =
        lower.contains("menu") ||
        lower.contains("available") ||
        lower.contains("drink") ||
        lower.contains("beverage") ||
        lower.contains("food");
            if (asksToday || asksWeek || asksMonth) {
                java.time.LocalDate today = java.time.LocalDate.now();
                java.time.LocalDate startDate = asksToday ? today : (asksWeek ? today.minusDays(6) : today.minusDays(29));
                String periodLabel = asksToday
                        ? "Today (" + today + ")"
                        : (asksWeek ? "Last 7 Days (" + startDate + " to " + today + ")" : "Last 30 Days (" + startDate + " to " + today + ")");

                int pOrders = 0, pCompleted = 0, pPending = 0;
                double pRev = 0.0;
                if (orderManager != null) {
                    for (int i = 0; i < orderManager.getCount(); i++) {
                        model.order.Order o = orderManager.getOrder(i);
                        if (o == null) continue;

                        java.time.LocalDate orderDate = null;
                        String created = o.getCreatedAt();
                        String slotId = o.getPickupSlotId();

                        // 1. Try parsing createdAt ("YYYY-MM-DD..." or "DD/MM/YYYY...")
                        if (created != null && created.trim().length() >= 10) {
                            String dStr = created.trim().substring(0, 10);
                            try {
                                if (dStr.charAt(4) == '-') {
                                    orderDate = java.time.LocalDate.parse(dStr);
                                } else if (dStr.charAt(2) == '/') {
                                    String[] parts = dStr.split("/");
                                    orderDate = java.time.LocalDate.of(
                                        Integer.parseInt(parts[2]),
                                        Integer.parseInt(parts[1]),
                                        Integer.parseInt(parts[0])
                                    );
                                }
                            } catch (Exception ignored) {}
                        }

                        // 2. Fallback: extract date from pickupSlotId (e.g., "P2026120401")
                        if (orderDate == null && slotId != null && slotId.startsWith("P") && slotId.length() >= 9) {
                            try {
                                String ymd = slotId.substring(1, 9);
                                orderDate = java.time.LocalDate.of(
                                    Integer.parseInt(ymd.substring(0, 4)),
                                    Integer.parseInt(ymd.substring(4, 6)),
                                    Integer.parseInt(ymd.substring(6, 8))
                                );
                            } catch (Exception ignored) {}
                        }

                        if (orderDate != null && !orderDate.isBefore(startDate) && !orderDate.isAfter(today)) {
                            pOrders++;
                            String st = o.getStatus() == null ? "" : o.getStatus();
                            if ("Completed".equalsIgnoreCase(st)) {
                                pCompleted++;
                                pRev += o.getTotalAmount();
                            } else if (!"Cancelled".equalsIgnoreCase(st)) {
                                pPending++;
                            }
                        }
                    }
                }
                double pAvg = pCompleted > 0 ? (pRev / pCompleted) : 0.0;
                reply = pOrders > 0
                    ? String.format("Sales Report — %s:\n• Total Orders: %d\n• Completed: %d | Active/Pending: %d\n• Completed Revenue: RM %.2f\n• Average Order Value: RM %.2f",
                        periodLabel, pOrders, pCompleted, pPending, pRev, pAvg)
                    : String.format("Sales Report — %s:\nNo orders recorded in this period. (All-time completed revenue: RM %.2f across %d orders.)",
                        periodLabel, totalRevenue, completedOrders);

            } else if (asksBest) {
                if (validFoodCount == 0 || sortedUnits[0] == 0) {
                    reply = "Top-Selling Ranking:\nNo completed item sales recorded yet.";
                } else {
                    // Check if owner asked for best seller in a specific category (e.g., "best drink", "top rice")
                    String targetCat = "";
                    if (lower.contains("rice")) targetCat = "rice";
                    else if (lower.contains("noodle")) targetCat = "noodle";
                    else if (lower.contains("snack")) targetCat = "snack";
                    else if (lower.contains("drink") || lower.contains("beverage")) targetCat = "drink";

                    if (!targetCat.isEmpty()) {
                        StringBuilder catRank = new StringBuilder("Top-Selling " + targetCat.toUpperCase() + " Items:\n");
                        int rank = 0;
                        for (int i = 0; i < validFoodCount; i++) {
                            String c = sortedFoods[i].getCategory() == null ? "" : sortedFoods[i].getCategory().toLowerCase();
                            boolean match = c.contains(targetCat) || ("drink".equals(targetCat) && c.contains("beverage"));
                            if (match) {
                                rank++;
                                catRank.append(String.format("%d. %s — %d sold (RM %.2f)\n",
                                        rank, sortedFoods[i].getName(), sortedUnits[i], sortedRev[i]));
                            }
                        }
                        reply = rank > 0 ? catRank.toString().trim() : "No menu items found in that category.";
                    } else {
                        boolean showAll = lower.contains("all") || lower.contains("full") || lower.contains("every");
                        int limit = showAll ? validFoodCount : Math.min(3, validFoodCount);
                        StringBuilder sb = new StringBuilder(showAll ? "Full Menu Sales Ranking:\n" : "Top-Selling Menu Ranking:\n");
                        for (int i = 0; i < limit; i++) {
                            if (!showAll && sortedUnits[i] == 0) break;
                            sb.append(String.format("%d. %s (%s) — %d sold (RM %.2f)\n",
                                    i + 1, sortedFoods[i].getName(), sortedFoods[i].getCategory(), sortedUnits[i], sortedRev[i]));
                        }
                        sb.append(String.format("Action Tip: Bundle #%d (%s) with a popular drink to lift average order value!",
                                1, sortedFoods[0].getName()));
                        reply = sb.toString().trim();
                    }
                }

            } else if (asksSlow) {
                if (validFoodCount == 0) {
                    reply = "Slow-Moving Item Alert:\nNo menu items found.";
                } else {
                    StringBuilder zeroItems = new StringBuilder();
                    int zeroCount = 0;
                    for (int i = 0; i < validFoodCount; i++) {
                        if (sortedUnits[i] == 0) {
                            zeroCount++;
                            zeroItems.append(String.format("• %s (%s) — RM %.2f [0 sold]\n",
                                    sortedFoods[i].getName(), sortedFoods[i].getCategory(), sortedFoods[i].getPrice()));
                        }
                    }

                    // Also list bottom 3 lowest-selling items (from slowest to slightly higher)
                    StringBuilder bottomItems = new StringBuilder();
                    int shownBottom = 0;
                    for (int i = validFoodCount - 1; i >= 0 && shownBottom < 3; i--) {
                        bottomItems.append(String.format("• %s (%s) — %d sold (RM %.2f)\n",
                                sortedFoods[i].getName(), sortedFoods[i].getCategory(), sortedUnits[i], sortedRev[i]));
                        shownBottom++;
                    }

                    if (zeroCount > 0 && !lower.contains("bottom") && !lower.contains("lowest")) {
                        reply = String.format("Slow-Moving & Zero-Sale Alert (%d item(s) with 0 sales):\n%sAction Tip: Run a 15%% trial discount or feature '%s' in a combo deal to kickstart orders.",
                                zeroCount, zeroItems.toString(), sortedFoods[validFoodCount - 1].getName());
                    } else {
                        reply = String.format("Lowest-Selling Menu Items (Bottom %d):\n%sAction Tip: Offer a 15%% lunch-hour discount on '%s' to boost demand.",
                                shownBottom, bottomItems.toString(), sortedFoods[validFoodCount - 1].getName());
                    }
                }

            } else if (asksStock) {
                if (ingredientManager == null || ingredientManager.getCount() == 0) {
                    reply = "Ingredient Inventory:\nNo ingredient records found in the system.";
                } else {
                    // Check if owner asked about a specific ingredient by name (e.g., "how much chicken left?")
                    StringBuilder specificIng = new StringBuilder();
                    for (int i = 0; i < ingredientManager.getCount(); i++) {
                        model.inventory.Ingredient ing = ingredientManager.getIngredient(i);
                        if (ing == null || ing.getName() == null) continue;
                        String ingLower = ing.getName().toLowerCase();
                        if (lower.contains(ingLower)) {
                            String status = ing.getQuantity() <= 0
                                    ? " [OUT OF STOCK]"
                                    : (ing.getQuantity() <= ing.getReorderLevel() ? " [LOW STOCK - Restock Needed]" : " [OK]");
                            specificIng.append(String.format("• %s: %.2f %s (Reorder Level: %.2f)%s\n",
                                    ing.getName(), ing.getQuantity(), ing.getUnit(), ing.getReorderLevel(), status));
                        }
                    }

                    if (specificIng.length() > 0) {
                        reply = "Ingredient Stock Check:\n" + specificIng.toString().trim();
                    } else if (lower.contains("all") || lower.contains("list") || lower.contains("every")
                            || lower.contains("have") || lower.contains("my")) {
                        StringBuilder allInv = new StringBuilder("Full Ingredient Inventory (" + ingredientManager.getCount() + " items):\n");
                        for (int i = 0; i < ingredientManager.getCount(); i++) {
                            model.inventory.Ingredient ing = ingredientManager.getIngredient(i);
                            if (ing != null) {
                                String flag = ing.getQuantity() <= 0 ? " [OUT OF STOCK]"
                                        : (ing.getQuantity() <= ing.getReorderLevel() ? " [LOW]" : "");
                                allInv.append(String.format("• %s: %.2f %s%s\n", ing.getName(), ing.getQuantity(), ing.getUnit(), flag));
                            }
                        }
                        reply = allInv.toString().trim();
                    } else {
                        reply = lowStockCount > 0
                            ? "Inventory Restock Alert (" + lowStockCount + " item(s) at or below reorder level):\n" + lowStockList.toString().trim()
                            : "Inventory Health: All " + ingredientManager.getCount() + " ingredients are sufficiently stocked above reorder levels.";
                    }
                }

            } else if (asksPeak) {
                int[] hourCounts = new int[24];
                int activeSlotOrders = 0;
                if (orderManager != null) {
                    for (int i = 0; i < orderManager.getCount(); i++) {
                        model.order.Order o = orderManager.getOrder(i);
                        if (o == null || "Cancelled".equalsIgnoreCase(o.getStatus())) continue;
                        String slotId = o.getPickupSlotId();
                        if (slotId != null && slotId.startsWith("P2026") && slotId.length() >= 11) {
                            try {
                                int slotNum = Integer.parseInt(slotId.substring(9, 11));
                                int h = (9 * 60 + (slotNum - 1) * 15) / 60;
                                if (h >= 0 && h < 24) {
                                    hourCounts[h]++;
                                    activeSlotOrders++;
                                }
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }

                int peakH = 12;
                int quietH = 15;
                for (int h = 9; h <= 17; h++) {
                    if (hourCounts[h] > hourCounts[peakH]) peakH = h;
                    if (hourCounts[h] < hourCounts[quietH]) quietH = h;
                }

                boolean asksQuiet = lower.contains("quiet") || lower.contains("off-peak") || lower.contains("off peak") || lower.contains("slowest hour") || lower.contains("least busy");
                boolean asksBreakdown = lower.contains("all") || lower.contains("breakdown") || lower.contains("hourly") || lower.contains("every");

                if (asksQuiet) {
                    reply = String.format("Quietest / Off-Peak Pickup Window:\n• Slowest Window: %02d:00 - %02d:59 (%d orders)\n• Action Tip: Launch a Happy Hour 10%% discount during %02d:00 - %02d:59 to attract afternoon students!",
                            quietH, quietH, hourCounts[quietH], quietH, quietH);
                } else if (asksBreakdown) {
                    StringBuilder hourly = new StringBuilder("Hourly Pickup Distribution (09:00 - 17:59):\n");
                    for (int h = 9; h <= 17; h++) {
                        String tag = (h == peakH && hourCounts[h] > 0) ? " [PEAK]" : "";
                        hourly.append(String.format("• %02d:00 - %02d:59: %d order(s)%s\n", h, h, hourCounts[h], tag));
                    }
                    reply = hourly.toString().trim();
                } else {
                    reply = String.format("Peak Hour & Kitchen Load:\n• Busiest Pickup Window: %02d:00 - %02d:59 (%d orders)\n• Quietest Window: %02d:00 - %02d:59 (%d orders)\n• Current Pending Queue: %d order(s)\n• Tip: Prepare bestsellers ahead of %02d:00 and run Happy Hour deals during off-peak hours.",
                            peakH, peakH, hourCounts[peakH], quietH, quietH, hourCounts[quietH], pendingOrders, peakH);
                }

            } else if (asksPromo) {
                // 1. Read live active discounts directly from DiscountManager in memory (with discounts.txt fallback)
                StringBuilder liveActivePromos = new StringBuilder();
                int liveActiveCount = 0;

                if (discountManager != null && discountManager.getCount() > 0) {
                    for (int i = 0; i < discountManager.getCount(); i++) {
                        model.discount.Discount d = discountManager.getDiscountByIndex(i);
                        if (d == null || !d.isActive()) continue;

                        liveActiveCount++;
                        String pName = d.getName() != null ? d.getName().trim() : "Promotion";
                        String pType = d.getType() != null ? d.getType().trim() : "";
                        double pVal = d.getDiscountValue();
                        double pMin = d.getMinimumSpend();
                        String pTargetRaw = d.getFoodId() != null ? d.getFoodId().trim() : "";

                        String resolvedTarget = pTargetRaw;
                        if (foodManager != null && !pTargetRaw.isEmpty()
                                && !"All".equalsIgnoreCase(pTargetRaw) && !"All Foods".equalsIgnoreCase(pTargetRaw)) {
                            for (int k = 0; k < foodManager.getCount(); k++) {
                                model.food.Food f = foodManager.getFood(k);
                                if (f != null && f.getFoodId() != null && f.getFoodId().equalsIgnoreCase(pTargetRaw)) {
                                    resolvedTarget = f.getName();
                                    break;
                                }
                            }
                        }

                        String targetText = (!resolvedTarget.isEmpty() && !"All".equalsIgnoreCase(resolvedTarget) && !"All Foods".equalsIgnoreCase(resolvedTarget))
                                ? " — Applies to: " + resolvedTarget : " — Applies to: All Foods";
                        String minText = (pMin > 0)
                                ? String.format(" (Min Spend: RM %.2f)", pMin) : "";

                        boolean isPercent = "ITEM".equalsIgnoreCase(pType) || "ORDER".equalsIgnoreCase(pType) || pType.toLowerCase().contains("percent");
                        String cleanVal = (pVal == Math.floor(pVal)) ? String.valueOf((int) pVal) : String.valueOf(pVal);

                        if (pName.contains("%") || pName.toLowerCase().contains("off")) {
                            liveActivePromos.append("• ").append(pName).append(targetText).append(minText).append("\n");
                        } else if ("BUNDLE".equalsIgnoreCase(pType)) {
                            if (pVal > 0 && !pName.contains("RM") && !pName.contains("%")) {
                                liveActivePromos.append(String.format("• %s (Bundle Price: RM %.2f)\n", pName, pVal));
                            } else {
                                liveActivePromos.append("• ").append(pName).append("\n");
                            }
                        } else if (isPercent && pVal > 0) {
                            liveActivePromos.append(String.format("• %s (%s%% OFF)%s%s\n", pName, cleanVal, targetText, minText));
                        } else if (pVal > 0) {
                            liveActivePromos.append(String.format("• %s (RM %.2f OFF)%s%s\n", pName, pVal, targetText, minText));
                        } else {
                            liveActivePromos.append("• ").append(pName).append(targetText).append(minText).append("\n");
                        }
                    }
                } else {
                    java.io.File dFile = new java.io.File("Data/discounts.txt");
                    if (!dFile.exists()) dFile = new java.io.File("SmartBite/Data/discounts.txt");
                    if (!dFile.exists()) dFile = new java.io.File("discounts.txt");
                    if (dFile.exists()) {
                        try (BufferedReader br = new BufferedReader(new FileReader(dFile))) {
                            String line;
                            while ((line = br.readLine()) != null) {
                                String[] parts = line.split("\\|");
                                if (parts.length > 6 && "true".equalsIgnoreCase(parts[6].trim())) {
                                    liveActiveCount++;
                                    String pName = parts[1].trim();
                                    String pType = parts.length > 2 ? parts[2].trim() : "";
                                    String pVal = parts.length > 3 ? parts[3].trim() : "0";
                                    String pTargetRaw = parts.length > 4 ? parts[4].trim() : "";
                                    String pMin = parts.length > 5 ? parts[5].trim() : "0";
                                    String cleanVal = pVal.endsWith(".0") ? pVal.substring(0, pVal.length() - 2) : pVal;
                                    boolean isPercent = "ITEM".equalsIgnoreCase(pType) || "ORDER".equalsIgnoreCase(pType) || pType.toLowerCase().contains("percent");
                                    if ("BUNDLE".equalsIgnoreCase(pType)) {
                                        String bundlePrice = (parts.length > 8 && !parts[8].trim().isEmpty()) ? parts[8].trim() : "";
                                        if (!bundlePrice.isEmpty() && !"0".equals(bundlePrice) && !"0.0".equals(bundlePrice)) {
                                            liveActivePromos.append(String.format("• %s (Bundle Price: RM %s)\n", pName, bundlePrice));
                                        } else {
                                            liveActivePromos.append("• ").append(pName).append("\n");
                                        }
                                    } else if (isPercent && !"0".equals(cleanVal)) {
                                        liveActivePromos.append(String.format("• %s (%s%% OFF)\n", pName, cleanVal));
                                    } else {
                                        liveActivePromos.append("• ").append(pName).append("\n");
                                    }
                                }
                            }
                        } catch (IOException ignored) {}
                    }
                }
                                
                // 2. Match SmartPromotionRecommendation logic
                String slowItemName = "Mee Goreng";
                int slowItemSold = Integer.MAX_VALUE;
                String bestMainName = "Nasi Lemak";
                String bestDrinkName = "Iced Milo";
                double bestBundleSave = 1.10;

                if (foodManager != null && foodManager.getCount() > 0) {
                    int fc = foodManager.getCount();
                    int[] unitsSold = new int[fc];
                    if (orderManager != null) {
                        for (int i = 0; i < orderManager.getCount(); i++) {
                            model.order.Order o = orderManager.getOrder(i);
                            if (o == null || "Cancelled".equalsIgnoreCase(o.getStatus())) continue;
                            model.order.OrderItem[] items = o.getItems();
                            for (int j = 0; j < o.getItemCount(); j++) {
                                if (items[j] == null || items[j].getFood() == null) continue;
                                String fId = items[j].getFood().getFoodId();
                                for (int k = 0; k < fc; k++) {
                                    model.food.Food f = foodManager.getFood(k);
                                    if (f != null && f.getFoodId().equalsIgnoreCase(fId)) {
                                        unitsSold[k] += items[j].getQuantity();
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    for (int k = 0; k < fc; k++) {
                        model.food.Food f = foodManager.getFood(k);
                        if (f == null || !f.isAvailable()) continue;
                        String cat = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                        if ((cat.contains("rice") || cat.contains("noodle")) && unitsSold[k] < slowItemSold) {
                            slowItemSold = unitsSold[k];
                            slowItemName = f.getName();
                        }
                    }
                    if (slowItemSold == Integer.MAX_VALUE) slowItemSold = 0;

                    int topMainUnits = -1;
                    double topMainPrice = 7.50;
                    int topDrinkUnits = -1;
                    double topDrinkPrice = 3.50;
                    for (int k = 0; k < fc; k++) {
                        model.food.Food f = foodManager.getFood(k);
                        if (f == null || !f.isAvailable()) continue;
                        String cat = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                        if ((cat.contains("rice") || cat.contains("noodle")) && unitsSold[k] > topMainUnits) {
                            topMainUnits = unitsSold[k];
                            bestMainName = f.getName();
                            topMainPrice = f.getPrice();
                        } else if ((cat.contains("drink") || cat.contains("beverage")) && unitsSold[k] > topDrinkUnits) {
                            topDrinkUnits = unitsSold[k];
                            bestDrinkName = f.getName();
                            topDrinkPrice = f.getPrice();
                        }
                    }
                    bestBundleSave = Math.round((topMainPrice + topDrinkPrice) * 0.10 * 10.0) / 10.0;
                    if (bestBundleSave < 0.50) bestBundleSave = 1.00;
                }

                double avgOrder = completedOrders > 0 ? (totalRevenue / completedOrders) : 10.0;
                double minSpend = Math.max(15.0, Math.ceil((avgOrder * 1.4) / 5.0) * 5.0);

                // 3. Detect whether owner asks for CURRENTLY ACTIVE promos vs NEW PROMO IDEAS
                boolean asksCurrentActive = lower.contains("active") || lower.contains("current")
                        || lower.contains("running") || lower.contains("ongoing") || lower.contains("on going")
                        || lower.contains("existing") || lower.contains("have give") || lower.contains("i give")
                        || lower.contains("i gave") || lower.contains("given") || lower.contains("already")
                        || lower.contains("my promo") || lower.contains("my discount");
                boolean asksBundlePromo = lower.contains("bundle") || lower.contains("combo") || lower.contains("pair");
                boolean asksSlowPromo = lower.contains("slow") || lower.contains("zero") || lower.contains("boost");

                if (asksCurrentActive) {
                    reply = liveActiveCount > 0
                            ? String.format("Currently Active Promotions (%d):\n%s\n(Note: Smart AI Recommendation cards activated on this dashboard also apply automatically at checkout.)",
                                liveActiveCount, liveActivePromos.toString().trim())
                            : "No manual discounts are currently active in discounts.txt. Any Smart AI Recommendation card you activated below will still apply at checkout!";
                } else if (asksBundlePromo) {
                    reply = String.format("Smart Bundle Promotion Idea:\n• Pair '%s' + '%s' with RM %.2f OFF (10%% bundle savings) to increase multi-item checkouts.",
                            bestMainName, bestDrinkName, bestBundleSave);
                } else if (asksSlowPromo) {
                    reply = String.format("Slow-Moving Item Promotion Idea:\n• Offer 15%% OFF on '%s' (currently %d sold) during peak lunch hours to boost initial trial orders.",
                            slowItemName, slowItemSold);
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format("Recommended Promotions Tailored to Your Stall:\n1. Slow-Moving Food Promotion: 15%% OFF on '%s' (currently %d sold) to boost trial orders.\n2. Smart Bundle Deal: Combine '%s' + '%s' for RM %.2f OFF.\n3. Order Value Threshold: 10%% OFF for orders above RM %.0f (just above your RM %.2f average order).",
                            slowItemName, slowItemSold, bestMainName, bestDrinkName, bestBundleSave, minSpend, avgOrder));

                    if (liveActiveCount > 0) {
                        sb.append(String.format("\n\nCurrently Active Discounts (%d):\n%s",
                                liveActiveCount, liveActivePromos.toString().trim()));
                    }
                    reply = sb.toString();
                }
            } else if (asksSale) {
                double avgOrder = completedOrders > 0 ? (totalRevenue / completedOrders) : 0.0;
                double pendingRev = 0.0;
                int cancelledCount = 0;
                double cancelledRev = 0.0;

                if (orderManager != null) {
                    for (int i = 0; i < orderManager.getCount(); i++) {
                        model.order.Order o = orderManager.getOrder(i);
                        if (o == null) continue;
                        String st = o.getStatus() == null ? "" : o.getStatus();
                        if ("Cancelled".equalsIgnoreCase(st)) {
                            cancelledCount++;
                            cancelledRev += o.getTotalAmount();
                        } else if (!"Completed".equalsIgnoreCase(st)) {
                            pendingRev += o.getTotalAmount();
                        }
                    }
                }

                // Find highest-revenue generating dish
                String topRevDish = "N/A";
                double topDishRev = 0.0;
                for (int i = 0; i < validFoodCount; i++) {
                    if (sortedRev[i] > topDishRev) {
                        topDishRev = sortedRev[i];
                        topRevDish = sortedFoods[i].getName();
                    }
                }

                if (lower.contains("average") || lower.contains("avg")) {
                    reply = String.format("Average Order Value (AOV):\n• Current AOV: RM %.2f across %d completed orders\n• Tip: Offer a bundle deal slightly above RM %.2f to lift average basket size!",
                            avgOrder, completedOrders, avgOrder);
                } else if (lower.contains("dish") || lower.contains("food") || lower.contains("item") || lower.contains("by food")) {
                    StringBuilder revRank = new StringBuilder("Revenue Breakdown by Dish:\n");
                    int limit = Math.min(5, validFoodCount);
                    for (int i = 0; i < limit; i++) {
                        if (sortedUnits[i] == 0) break;
                        revRank.append(String.format("%d. %s — RM %.2f (%d sold)\n",
                                i + 1, sortedFoods[i].getName(), sortedRev[i], sortedUnits[i]));
                    }
                    reply = revRank.toString().trim();
                } else {
                    reply = String.format(
                        "Live Sales & Revenue Report (All-Time):\n• Completed Revenue: RM %.2f (%d completed orders)\n• Pending/In-Progress Revenue: RM %.2f (%d active orders)\n• Average Order Value: RM %.2f\n• Highest Revenue Dish: %s (RM %.2f)%s",
                        totalRevenue, completedOrders, pendingRev, pendingOrders, avgOrder, topRevDish, topDishRev,
                        cancelledCount > 0 ? String.format("\n• Cancelled Orders: %d (RM %.2f missed)", cancelledCount, cancelledRev) : ""
                    );
                }

            } else if (asksOrder) {
                int cancelledCount = 0;
                StringBuilder pendingDetails = new StringBuilder();
                int shownPending = 0;

                if (orderManager != null) {
                    for (int i = 0; i < orderManager.getCount(); i++) {
                        model.order.Order o = orderManager.getOrder(i);
                        if (o == null) continue;
                        String st = o.getStatus() == null ? "" : o.getStatus();
                        if ("Cancelled".equalsIgnoreCase(st)) {
                            cancelledCount++;
                        } else if (!"Completed".equalsIgnoreCase(st)) {
                            if (shownPending < 5) {
                                pendingDetails.append(String.format("• %s [%s] — RM %.2f (Slot: %s)\n",
                                        o.getOrderId(), st, o.getTotalAmount(),
                                        o.getPickupSlotId() == null ? "N/A" : o.getPickupSlotId()));
                                shownPending++;
                            }
                        }
                    }
                }

                double completionRate = totalOrders > 0 ? (completedOrders * 100.0 / totalOrders) : 0.0;

                if (lower.contains("pending") || lower.contains("queue") || lower.contains("active") || lower.contains("list")) {
                    reply = pendingOrders > 0
                            ? String.format("Active / Pending Kitchen Queue (%d order(s)):\n%s",
                                pendingOrders, pendingDetails.toString().trim())
                            : "Active / Pending Kitchen Queue:\nAll caught up! There are 0 pending orders right now.";
                } else {
                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format("Order Queue & Fulfillment Status:\n• Total Orders: %d\n• Pending / Preparing: %d\n• Completed: %d (%.1f%% completion rate)\n• Cancelled: %d",
                            totalOrders, pendingOrders, completedOrders, completionRate, cancelledCount));
                    if (pendingOrders > 0) {
                        sb.append("\n\nNext Up in Queue:\n").append(pendingDetails.toString().trim());
                    }
                                        reply = sb.toString();
                }

            } else if (asksMenu) {

                boolean drinkOnly =
                        lower.contains("drink") ||
                        lower.contains("beverage");

                boolean asksUnavailable =
                        lower.contains("unavailable") ||
                        lower.contains("out of stock");

                boolean showAll =
                        lower.contains("all") ||
                        lower.contains("full") ||
                        lower.contains("every");

                StringBuilder menuReply = new StringBuilder();
                int shown = 0;

                if (foodManager != null) {
                    for (int i = 0; i < foodManager.getCount(); i++) {

                        model.food.Food f = foodManager.getFood(i);
                        if (f == null) continue;

                        String name = f.getName() == null
                                ? "" : f.getName().toLowerCase();

                        String category = f.getCategory() == null
                                ? "" : f.getCategory().toLowerCase();

                        boolean isDrink =
        category.contains("drink") ||
        category.contains("beverage") ||
        name.contains("milo") ||
        name.contains("coffee") ||
        name.contains("juice") ||
        name.contains("water") ||
        name.contains("smoothie") ||
        name.contains("latte") ||
        name.contains("milk") ||
        name.contains("tea ");
                        if (drinkOnly && !isDrink) continue;

                        boolean available =
                                isAvailableForCombo(f, foodIngredientManager);

                        if (asksUnavailable && available) continue;

                        if (!asksUnavailable && !showAll && !available) {
                            continue;
                        }

                        menuReply.append(String.format(
                                "• %s (%s) — RM %.2f [%s]\n",
                                f.getName(),
                                f.getCategory(),
                                f.getPrice(),
                                available ? "Available" : "Unavailable"
                        ));

                        shown++;
                    }
                }

                String heading = drinkOnly
                        ? "SmartBite Drink Menu:\n"
                        : "SmartBite Food Menu:\n";

                if (shown == 0) {
                    reply = drinkOnly
                            ? "No matching drinks were found in the menu."
                            : "No matching menu items were found.";
                } else {
                    reply = heading + menuReply.toString().trim();
                }

            } else {

                String topName = (validFoodCount > 0) ? sortedFoods[0].getName() : "N/A";
                int topQty = (validFoodCount > 0) ? sortedUnits[0] : 0;
                String lowName = (validFoodCount > 0) ? sortedFoods[validFoodCount - 1].getName() : "N/A";
                int lowQty = (validFoodCount > 0) ? sortedUnits[validFoodCount - 1] : 0;
                reply = String.format(
                    "SmartBite Business Overview:\n• Completed Revenue: RM %.2f (%d completed orders)\n• #1 Best Seller: %s (%d sold)\n• Slowest Item: %s (%d sold)\n• Low-Stock Alerts: %d item(s)\nTry asking: 'today sales', 'this week revenue', 'top 3 best sellers', 'zero sales', 'peak hour', or 'all inventory'.",
                    totalRevenue, completedOrders, topName, topQty, lowName, lowQty, lowStockCount
                );
            }
       } else {
            // Collect only currently AVAILABLE food items for students using pure arrays
            StringBuilder availableMenu = new StringBuilder();
            StringBuilder budgetMatches = new StringBuilder();
            StringBuilder categoryMatches = new StringBuilder();
            StringBuilder bothMatches = new StringBuilder();
            StringBuilder keywordMatches = new StringBuilder();
            StringBuilder milkAlternatives = new StringBuilder();

            int maxFoods = (foodManager != null) ? foodManager.getCount() : 0;
            model.food.Food[] availableFoods = new model.food.Food[maxFoods];
            int availableCount = 0;

            String requestedCategory = "";
            String excludedCategory = "";

            boolean isNegative = lower.contains("dont want") || lower.contains("don't want")
                    || lower.contains("do not want") || lower.contains("no ")
                    || lower.contains("not ") || lower.contains("without") || lower.contains("wihout")
                    || lower.contains("except") || lower.contains("exclude");

            boolean wantsRice = lower.contains("rice");
            boolean wantsNoodle = lower.contains("noodle");
            boolean wantsSnack = lower.contains("snack");
            boolean wantsDrink = lower.contains("drink") || lower.contains("beverage");

            // Detect any "or" / "/" single-choice pattern (e.g., "rice or snack", "spicy or sweet", "chicken or milo")
            boolean isOrChoice = lower.contains(" or ") || lower.contains("/") || lower.contains("either ");

            boolean hasExplicitComboWord = lower.contains("pack") || lower.contains("combo") || lower.contains("set meal");

            // Check if student wants a multi-item combo/pack (supports 2, 3, or 4 categories, even with "without X")
            boolean isComboRequest = !isOrChoice && (
                    hasExplicitComboWord
                    || (!isNegative && (
                            ((wantsRice || wantsNoodle) && (wantsDrink || wantsSnack))
                            || (wantsRice && wantsNoodle)
                            || (wantsDrink && wantsSnack)
                    ))
            );

            // Collect ALL mentioned categories joined by "/" (supports any 2, 3, or 4 categories with "or")
            String targetCat = "";
            if (wantsRice) targetCat += (targetCat.isEmpty() ? "" : "/") + "rice";
            if (wantsNoodle) targetCat += (targetCat.isEmpty() ? "" : "/") + "noodle";
            if (wantsSnack) targetCat += (targetCat.isEmpty() ? "" : "/") + "snack";
            if (wantsDrink) targetCat += (targetCat.isEmpty() ? "" : "/") + "drink";

            if (!targetCat.isEmpty()) {
                if (isNegative) {
                    excludedCategory = targetCat;
                } else {
                    requestedCategory = targetCat;
                }
            }
            

            // Detect budget limit if student mentions a number like "10", "rm10", or "RM 8.50"
           
            double budgetLimit = -1;
            if (lower.contains("rm") || lower.contains("budget") || lower.contains("under")
                    || lower.contains("below") || lower.contains("cheap") || isComboRequest) {
                String numStr = "";
                boolean foundDigit = false;
                for (int i = 0; i < lower.length(); i++) {
                    char ch = lower.charAt(i);
                    if ((ch >= '0' && ch <= '9') || (foundDigit && ch == '.')) {
                        numStr += ch;
                        foundDigit = true;
                    } else if (foundDigit) {
                        break;
                    }
                }
                if (!numStr.isEmpty()) {
                    try {
                        budgetLimit = Double.parseDouble(numStr);
                    } catch (NumberFormatException ignored) {}
                }
            }

            String[] words = lower.replaceAll("[^a-z0-9 ]", " ").split("\\s+");

            if (foodManager != null) {
            // 1. Collect all available & non-excluded foods first
            for (int i = 0; i < foodManager.getCount(); i++) {
                model.food.Food f = foodManager.getFood(i);
                if (f == null || !f.isAvailable() || !f.isManualAvailable() || !f.isStockAvailable()) continue;

                String cat = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                boolean isExcluded = false;
                if (!excludedCategory.isEmpty()) {
                    String[] exCats = excludedCategory.split("/");
                    for (int eIdx = 0; eIdx < exCats.length; eIdx++) {
                        if (cat.contains(exCats[eIdx]) || ("drink".equals(exCats[eIdx]) && cat.contains("beverage"))) {
                            isExcluded = true;
                            break;
                        }
                    }
                }
                if (isExcluded) continue;
                availableFoods[availableCount++] = f;
            }

            // 2. Sort availableFoods by Category first (Rice -> Noodles -> Snacks -> Drinks),
            //    then by Price from cheapest to most expensive (Pure Java Bubble Sort, no java.util)
            for (int i = 0; i < availableCount - 1; i++) {
                for (int j = 0; j < availableCount - 1 - i; j++) {
                    String catA = availableFoods[j].getCategory() == null ? "" : availableFoods[j].getCategory().toLowerCase();
                    String catB = availableFoods[j + 1].getCategory() == null ? "" : availableFoods[j + 1].getCategory().toLowerCase();

                    int rankA = catA.contains("rice") ? 1 : (catA.contains("noodle") ? 2 : (catA.contains("snack") ? 3 : 4));
                    int rankB = catB.contains("rice") ? 1 : (catB.contains("noodle") ? 2 : (catB.contains("snack") ? 3 : 4));

                    boolean needSwap = false;
                    if (rankA > rankB) {
                        needSwap = true;
                    } else if (rankA == rankB && availableFoods[j].getPrice() > availableFoods[j + 1].getPrice()) {
                        needSwap = true;
                    }

                    if (needSwap) {
                        model.food.Food tempFood = availableFoods[j];
                        availableFoods[j] = availableFoods[j + 1];
                        availableFoods[j + 1] = tempFood;
                    }
                }
            }

            // 3. Process all sorted foods for menu, budget, category, and keyword matching
            for (int i = 0; i < availableCount; i++) {
                model.food.Food f = availableFoods[i];
                String nameLower = f.getName() == null ? "" : f.getName().toLowerCase();
                String descLower = f.getDescription() == null ? "" : f.getDescription().toLowerCase();
                String cat = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                    String line = String.format("• %s (%s) — RM %.2f\n", f.getName(), f.getCategory(), f.getPrice());
                    availableMenu.append(line);

                    boolean matchesBudget = (budgetLimit > 0 && f.getPrice() <= budgetLimit);
                    if (matchesBudget) {
                        budgetMatches.append(line);
                    }

                    // Match ANY requested category (works for single category or "X or Y" / "X or Y or Z")
                    boolean matchesCategory = false;
                    if (!requestedCategory.isEmpty()) {
                        String[] reqCats = requestedCategory.split("/");
                        for (int rIdx = 0; rIdx < reqCats.length; rIdx++) {
                            if (cat.contains(reqCats[rIdx]) || ("drink".equals(reqCats[rIdx]) && cat.contains("beverage"))) {
                                matchesCategory = true;
                                break;
                            }
                        }
                    }

                    if (matchesCategory) {
                        categoryMatches.append(line);
                    }
                    if (matchesBudget && matchesCategory) {
                        bothMatches.append(line);
                    }

                    // Match spicy synonyms (works alone or in "spicy or sweet")
                    if (lower.contains("spicy") || lower.contains("hot") || lower.contains("pedas")) {
                        if (nameLower.contains("sambal") || descLower.contains("sambal")
                                || descLower.contains("fiery") || descLower.contains("chili")
                                || nameLower.contains("curry") || descLower.contains("curry")
                                || nameLower.contains("rendang") || descLower.contains("spicy")) {
                            if (keywordMatches.indexOf(line) == -1) {
                                keywordMatches.append(line);
                            }
                        }
                    }

                    // Match sweet synonyms (works alone or in "spicy or sweet")
                    if (lower.contains("sweet") || lower.contains("dessert") || lower.contains("manis")) {
                        if (nameLower.contains("milo") || nameLower.contains("teh tarik")
                                || nameLower.contains("juice") || nameLower.contains("lemon tea")
                                || descLower.contains("sweet") || descLower.contains("chocolate")
                                || descLower.contains("honey") || descLower.contains("condensed")) {
                            if (keywordMatches.indexOf(line) == -1) {
                                keywordMatches.append(line);
                            }
                        }
                    }

                    // Match any food/ingredient words (also supports "chicken or egg", "milo or juice", etc.)
                    for (String w : words) {
                        if (w.length() < 3) continue;
                        if (w.equals("want") || w.equals("have") || w.equals("which") || w.equals("one")
                                || w.equals("should") || w.equals("buy") || w.equals("can") || w.equals("what")
                                || w.equals("the") || w.equals("for") || w.equals("with") || w.equals("any")
                                || w.equals("give") || w.equals("show") || w.equals("food") || w.equals("meal")
                                || w.equals("menu") || w.equals("recommend") || w.equals("suggestion")
                                || w.equals("budget") || w.equals("under") || w.equals("below") || w.equals("cheap")
                                || w.equals("dont") || w.equals("not") || w.equals("either") || w.equals("neither")
                                || w.equals("help") || w.equals("pack") || w.equals("include") || w.equals("and")
                                || w.equals("lunch") || w.equals("luanch") || w.equals("dinner") || w.equals("combo")
                                || w.equals("rice") || w.equals("noodle") || w.equals("noodles")
                                || w.equals("snack") || w.equals("snacks") || w.equals("drink") || w.equals("drinks")) {
                            continue;
                        }
                        if (nameLower.contains(w) || descLower.contains(w)) {
                            if (keywordMatches.indexOf(line) == -1) {
                                keywordMatches.append(line);
                            }
                        }
                    }

                    // If student mixes a category AND a specific item with "or" (e.g., "rice or milo")
                    if (isOrChoice && matchesCategory && keywordMatches.length() > 0) {
                        if (keywordMatches.indexOf(line) == -1) {
                            keywordMatches.append(line);
                        }
                    }

                    if (nameLower.contains("teh tarik") || nameLower.contains("milo") || descLower.contains("milk") || descLower.contains("condensed")) {
                        milkAlternatives.append(line);
                    }
                }
            }

            String excludeNote = excludedCategory.isEmpty() ? "" : " (excluding " + excludedCategory + "s)";

            if (lower.contains("promo") || lower.contains("discount") || lower.contains("deal") || lower.contains("offer")) {
                reply = activePromos > 0
                    ? "Active SmartBite Promotions:\n" + promoList.toString().trim() + "\nDiscounts are applied automatically at checkout!"
                    : "No active promotions right now, but most of our student meals are under RM 10.00!";
            } else if (isComboRequest) {
                boolean wantsCheapest = lower.contains("cheapest") || lower.contains("lowest") || lower.contains("budget") || lower.contains("most affordable");
                boolean wantsExpensive = lower.contains("expensive") || lower.contains("priciest") || lower.contains("highest");
                model.food.Food[] riceArr = new model.food.Food[availableCount];
                model.food.Food[] noodleArr = new model.food.Food[availableCount];
                model.food.Food[] snackArr = new model.food.Food[availableCount];
                model.food.Food[] drinkArr = new model.food.Food[availableCount];
                int riceCount = 0, noodleCount = 0, snackCount = 0, drinkCount = 0;

                for (int i = 0; i < availableCount; i++) {
                    model.food.Food f = availableFoods[i];
                    String c = f.getCategory() == null ? "" : f.getCategory().toLowerCase();
                    if (c.contains("rice")) riceArr[riceCount++] = f;
                    else if (c.contains("noodle")) noodleArr[noodleCount++] = f;
                    else if (c.contains("snack")) snackArr[snackCount++] = f;
                    else if (c.contains("drink") || c.contains("beverage")) drinkArr[drinkCount++] = f;
                }

                model.food.Food[][] buckets = new model.food.Food[4][availableCount];
                int[] bucketSizes = new int[4];
                int bucketCount = 0;

                if (wantsRice && riceCount > 0) {
                    buckets[bucketCount] = riceArr;
                    bucketSizes[bucketCount++] = riceCount;
                }
                if (wantsNoodle && noodleCount > 0) {
                    buckets[bucketCount] = noodleArr;
                    bucketSizes[bucketCount++] = noodleCount;
                }
                if (wantsSnack && snackCount > 0) {
                    buckets[bucketCount] = snackArr;
                    bucketSizes[bucketCount++] = snackCount;
                }
                if (wantsDrink && drinkCount > 0) {
                    buckets[bucketCount] = drinkArr;
                    bucketSizes[bucketCount++] = drinkCount;
                }

                // If student only said "pack rm20 lunch without X" without naming specific categories,
                // automatically pick up to 2 remaining non-excluded categories to form a combo!
                if (bucketCount < 2) {
                    bucketCount = 0;
                    model.food.Food[] mainArr = new model.food.Food[riceCount + noodleCount];
                    int mainCount = 0;
                    for (int i = 0; i < riceCount; i++) mainArr[mainCount++] = riceArr[i];
                    for (int i = 0; i < noodleCount; i++) mainArr[mainCount++] = noodleArr[i];

                    if (mainCount > 0) {
                        buckets[bucketCount] = mainArr;
                        bucketSizes[bucketCount++] = mainCount;
                    }
                    if (drinkCount > 0 && bucketCount < 2) {
                        buckets[bucketCount] = drinkArr;
                        bucketSizes[bucketCount++] = drinkCount;
                    }
                    if (snackCount > 0 && bucketCount < 2) {
                        buckets[bucketCount] = snackArr;
                        bucketSizes[bucketCount++] = snackCount;
                    }
                    // If main (rice + noodles) was excluded (e.g., "pack without rice or noodles"),
                    // combine remaining Snack + Drink as the combo!
                    if (bucketCount < 2 && snackCount > 0 && drinkCount > 0) {
                        bucketCount = 0;
                        buckets[bucketCount] = snackArr;
                        bucketSizes[bucketCount++] = snackCount;
                        buckets[bucketCount] = drinkArr;
                        bucketSizes[bucketCount++] = drinkCount;
                    }
                
                // If BOTH drink and snack were excluded (e.g., "pack rm20 lunch without drink and snack"),
                    // pair Rice + Noodles together as a 2-main combo!
                    if (bucketCount < 2 && riceCount > 0 && noodleCount > 0) {
                        bucketCount = 0;
                        buckets[bucketCount] = riceArr;
                        bucketSizes[bucketCount++] = riceCount;
                        buckets[bucketCount] = noodleArr;
                        bucketSizes[bucketCount++] = noodleCount;
                    }
                }
                int maxCombos = 200;
                model.food.Food[][] combos = new model.food.Food[maxCombos][bucketCount];
                int comboListSize = 0;

                if (bucketCount >= 2 && bucketSizes[0] > 0) {
                    for (int i = 0; i < bucketSizes[0] && comboListSize < maxCombos; i++) {
                        combos[comboListSize][0] = buckets[0][i];
                        comboListSize++;
                    }

                    for (int b = 1; b < bucketCount; b++) {
                        model.food.Food[][] nextCombos = new model.food.Food[maxCombos][bucketCount];
                        int nextSize = 0;
                        for (int cIdx = 0; cIdx < comboListSize && nextSize < maxCombos; cIdx++) {
                            for (int itemIdx = 0; itemIdx < bucketSizes[b] && nextSize < maxCombos; itemIdx++) {
                                for (int k = 0; k < b; k++) {
                                    nextCombos[nextSize][k] = combos[cIdx][k];
                                }
                                nextCombos[nextSize][b] = buckets[b][itemIdx];
                                nextSize++;
                            }
                        }
                        combos = nextCombos;
                        comboListSize = nextSize;
                    }
                }

                // 1. Pure Java Bubble Sort on combos by total price (ascending by default/cheapest, descending if expensive)
                for (int i = 0; i < comboListSize - 1; i++) {
                    for (int j = 0; j < comboListSize - 1 - i; j++) {
                        double totalA = 0;
                        double totalB = 0;
                        for (int b = 0; b < bucketCount; b++) {
                            totalA += combos[j][b].getPrice();
                            totalB += combos[j + 1][b].getPrice();
                        }
                        boolean needSwap = wantsExpensive ? (totalA < totalB) : (totalA > totalB);
                        if (needSwap) {
                            model.food.Food[] tempCombo = combos[j];
                            combos[j] = combos[j + 1];
                            combos[j + 1] = tempCombo;
                        }
                    }
                }

                // 2. Build formatted combo lines from the sorted combos
                StringBuilder validCombos = new StringBuilder();
                String cheapestCombo = "";
                double cheapestTotal = Double.MAX_VALUE;
                int shownCount = 0;
                int maxToShow = (wantsCheapest || wantsExpensive) ? 3 : 5;

                for (int c = 0; c < comboListSize; c++) {
                    double comboTotal = 0;
                    StringBuilder comboLine = new StringBuilder("• ");
                    for (int b = 0; b < bucketCount; b++) {
                        if (b > 0) comboLine.append(" + ");
                        comboLine.append(String.format("%s (RM %.2f)", combos[c][b].getName(), combos[c][b].getPrice()));
                        comboTotal += combos[c][b].getPrice();
                    }
                    comboLine.append(String.format(" = RM %.2f\n", comboTotal));

                    if (comboTotal < cheapestTotal) {
                        cheapestTotal = comboTotal;
                        cheapestCombo = comboLine.toString().trim();
                    }

                    if (budgetLimit <= 0 || comboTotal <= budgetLimit) {
                        if (shownCount < maxToShow) {
                            validCombos.append(comboLine.toString());
                            shownCount++;
                        }
                    }
                }

                // 3. Output sorted results with matching title
                if (validCombos.length() > 0) {
                    String title = "Recommended Meal Combos";
                    if (wantsCheapest) title = "Cheapest Meal Combos (Lowest to Highest)";
                    else if (wantsExpensive) title = "Most Expensive Meal Combos (Highest to Lowest)";

                    String header = budgetLimit > 0
                            ? String.format("%s Within RM %.2f:\n", title, budgetLimit)
                            : title + ":\n";
                    reply = header + validCombos.toString().trim();
                } else if (!cheapestCombo.isEmpty() && budgetLimit > 0) {
                    // Fallback: pick 2 items (or 1 item) from requested buckets that fit within budgetLimit
                    StringBuilder partialCombos = new StringBuilder();
                    int partialCount = 0;

                    // Try 2-item combinations from different requested buckets
                    for (int b1 = 0; b1 < bucketCount && partialCount < 4; b1++) {
                        for (int b2 = b1 + 1; b2 < bucketCount && partialCount < 4; b2++) {
                            for (int i = 0; i < bucketSizes[b1] && partialCount < 4; i++) {
                                for (int j = 0; j < bucketSizes[b2] && partialCount < 4; j++) {
                                    double pairTotal = buckets[b1][i].getPrice() + buckets[b2][j].getPrice();
                                    if (pairTotal <= budgetLimit) {
                                        partialCombos.append(String.format("• %s (RM %.2f) + %s (RM %.2f) = RM %.2f\n",
                                                buckets[b1][i].getName(), buckets[b1][i].getPrice(),
                                                buckets[b2][j].getName(), buckets[b2][j].getPrice(),
                                                pairTotal));
                                        partialCount++;
                                    }
                                }
                            }
                        }
                    }

                    // If even 2 items exceed budget, pick single items from requested buckets within budget
                    if (partialCount == 0) {
                        for (int b = 0; b < bucketCount && partialCount < 4; b++) {
                            for (int i = 0; i < bucketSizes[b] && partialCount < 4; i++) {
                                if (buckets[b][i].getPrice() <= budgetLimit) {
                                    partialCombos.append(String.format("• %s (%s) — RM %.2f\n",
                                            buckets[b][i].getName(), buckets[b][i].getCategory(), buckets[b][i].getPrice()));
                                    partialCount++;
                                }
                            }
                        }
                    }

                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format("Sorry, we couldn't pack all %d items within RM %.2f (full combo starts at RM %.2f:\n%s).\n\n",
                            bucketCount, budgetLimit, cheapestTotal, cheapestCombo));

                    if (partialCombos.length() > 0) {
                        sb.append(String.format("However, here are partial options from your picks within RM %.2f:\n%s",
                                budgetLimit, partialCombos.toString().trim()));
                    }
                    reply = sb.toString().trim();
                } else if (budgetLimit > 0 && budgetMatches.length() > 0) {
                    reply = String.format("Only one food category remains after your exclusions, so here are individual options within RM %.2f:\n%s",
                            budgetLimit, budgetMatches.toString().trim());
                } else if (availableMenu.length() > 0) {
                    reply = "Only one food category remains after your exclusions, so here are the available individual items:\n"
                            + availableMenu.toString().trim();
                } else {
                    reply = "Sorry, we don't have enough available items to build that combo right now.";
                }
            } else if (budgetLimit > 0 && !requestedCategory.isEmpty()) {
                String catDisplay = requestedCategory.replace("/", " or ");
                if (bothMatches.length() > 0) {
                    reply = String.format("Available %s items within RM %.2f:\n%s",
                        catDisplay, budgetLimit, bothMatches.toString().trim());
                } else if (budgetMatches.length() > 0) {
                    reply = String.format("Sorry, there are no %s items available under RM %.2f right now.\n\nHowever, here are other items within RM %.2f:\n%s",
                        catDisplay, budgetLimit, budgetLimit, budgetMatches.toString().trim());
                } else {
                    reply = String.format("Sorry, no %s items (or other meals) are priced under RM %.2f right now.",
                        catDisplay, budgetLimit);
                }
            } else if (budgetLimit > 0) {
                StringBuilder budgetKeywordMatches = new StringBuilder();
                if (foodManager != null && keywordMatches.length() > 0) {
                    for (int i = 0; i < availableCount; i++) {
                        model.food.Food f = availableFoods[i];
                        String line = String.format("• %s (%s) — RM %.2f\n", f.getName(), f.getCategory(), f.getPrice());
                        if (f.getPrice() <= budgetLimit && keywordMatches.indexOf(line) != -1) {
                            budgetKeywordMatches.append(line);
                        }
                    }
                }

                if (budgetKeywordMatches.length() > 0) {
                    reply = String.format("Matching items within RM %.2f%s:\n%s",
                            budgetLimit, excludeNote, budgetKeywordMatches.toString().trim());
                } else if (keywordMatches.length() > 0 && budgetMatches.length() > 0) {
                    reply = String.format("Sorry, no matching items are available within RM %.2f right now.\n\nHowever, here are other items within RM %.2f%s:\n%s",
                            budgetLimit, budgetLimit, excludeNote, budgetMatches.toString().trim());
                } else if (budgetMatches.length() > 0) {
                    reply = String.format("Available Meals Within RM %.2f%s:\n%s",
                            budgetLimit, excludeNote, budgetMatches.toString().trim());
                } else {
                    reply = String.format("Sorry, no available items%s are priced under RM %.2f right now.",
                            excludeNote, budgetLimit);
                }
            } else if (lower.contains("milk")) {
                if (milkAlternatives.length() > 0) {
                    reply = "Sorry, we don't serve plain milk on the menu.\n\nHowever, you might enjoy these creamy/milk-based drinks:\n"
                        + milkAlternatives.toString().trim();
                } else {
                    reply = "Sorry, we don't have milk on the menu right now. Try asking for 'drinks' to see available beverages!";
                }
            } else if (keywordMatches.length() > 0) {
                reply = "Here are the matching available items:\n" + keywordMatches.toString().trim();
            } else if (categoryMatches.length() > 0) {
                reply = "Matching Available Dishes:\n" + categoryMatches.toString().trim();
            } else if (lower.contains("popular") || lower.contains("best") || lower.contains("top") || lower.contains("favorite")) {
                reply = topFoodQty > 0
                    ? String.format("Student Top Pick:\nOur #1 bestseller is %s (%d ordered)!\n\nOther Available Items:\n%s",
                        topFoodName, topFoodQty, availableMenu.toString().trim())
                    : "Available Menu Items:\n" + availableMenu.toString().trim();
            } else if (lower.contains("pickup") || lower.contains("collect") || lower.contains("time") || lower.contains("slot")) {
                reply = "Pickup Guide:\nChoose your preferred 15-minute pickup slot (9:00 AM – 5:00 PM) during checkout, then collect your order at the stall counter using your Order ID.";
            } else if (lower.contains("pending") || lower.contains("queue") || lower.contains("wait") || lower.contains("in front") || lower.contains("order")) {
                int estMinutes = Math.max(5, pendingOrders * 3);
                reply = pendingOrders > 0
                    ? String.format("Live Kitchen Queue:\nThere are currently %d active/pending order(s) ahead in the queue (estimated wait: ~%d mins).\nYou can check your exact Order ID status in 'My Orders'!", pendingOrders, estMinutes)
                    : "Live Kitchen Queue:\nGood news! There are currently 0 pending orders ahead — your order can be prepared right away!";
            } else if (lower.contains("recommend") || lower.contains("eat") || lower.contains("hungry") || lower.contains("menu") || lower.contains("food") || !excludedCategory.isEmpty()) {
                reply = availableMenu.length() > 0
                    ? String.format("Here are our freshly available dishes today%s:\n%s", excludeNote, availableMenu.toString().trim())
                    : "All matching items are currently sold out. Please check back soon!";
            } else {
                reply = "Sorry, I couldn't find that specific item on our menu.\n\nYou can ask me:\n• 'What food do you recommend?'\n• 'Meals under RM 10'\n• 'Pack a RM 15 lunch with rice and drink'\n• 'What is the most popular dish?'";
            }
        }

        return "{\"success\":true,\"reply\":\"" + escapeJson(reply) + "\"}";
    }

    
         private static String loadGeminiApiKey() {

         String key = System.getenv("GEMINI_API_KEY");

         if (key != null && !key.trim().isEmpty()) {
             return key.trim();
       }

         java.io.File cfg = new java.io.File("config.txt");

        if (!cfg.exists()) {
             return "";
       }

         try (BufferedReader br =
               new BufferedReader(new FileReader(cfg))) {

         String line;

         while ((line = br.readLine()) != null) {

              line = line.trim();

              if (line.startsWith("GEMINI_API_KEY=")) {

                 return line.substring(
                         "GEMINI_API_KEY=".length()).trim();
                }
            }

        } catch (IOException e) {

             System.err.println(
                   "Unable to read Gemini API key: " + e.getMessage());
        }

         return "";
   }

         
    private static String callGeminiQuickChat(String apiKey, String prompt) throws Exception {
        java.net.URL url = new java.net.URL(
           "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=" + apiKey
        );
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setDoOutput(true);

        String payload = "{\"contents\":[{\"parts\":[{\"text\":\"" + escapeJson(prompt) + "\"}]}]}";
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        if (conn.getResponseCode() != 200) return null;

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) response.append(line);
        }

        String raw = response.toString();
        int idx = raw.indexOf("\"text\":");
        if (idx == -1) return null;
        int start = raw.indexOf("\"", idx + 7) + 1;
        StringBuilder extracted = new StringBuilder();
        boolean escaped = false;
        for (int i = start; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (escaped) {
                if (c == 'n') extracted.append('\n');
                else if (c == 't') extracted.append('\t');
                else extracted.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                extracted.append(c);
            }
        }
        return extracted.toString();
    }

    public static String getFoodRecommendation(double budget, String preference) {
        return "We recommend Chicken Rice (RM 8.90) which fits within your budget.";
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\r", "")
                    .replace("\n", "\\n");
    }

    public static String getSmartPromotionsJson(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager) {
        try {
            AIRecommendationEngine promoEngine = new SmartPromotionRecommendation();
            String promotionsArrayJson = promoEngine.executeAnalysis(foodManager, orderManager, pickupManager);
            return "{\"success\":true,\"promotions\":" + promotionsArrayJson + "}";
        } catch (InsufficientSalesDataException e) {
            return "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}";
        } catch (Exception e) {
            return "{\"success\":false,\"error\":\"Failed to generate smart promotions.\"}";
        }
    }
}   

