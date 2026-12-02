package model.ai;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AiHelper {

    private static final String SALES_API_KEY = "YOUR_API_KEY_HERE";      // Put your api key
    private static final String RECOMMEND_API_KEY = "YOUR_API_KEY_HERE";  // Put your api key

    private static final String[] PREFERRED_MODELS = {
        "gemini-flash-latest",
        "gemini-flash-lite-latest"
    };

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_MODELS = 50;

    // Backend data files (aligned with Main.java & ApiServer.java)
    private static final String FOODS_FILE = "foods.txt";
    private static final String ORDERS_FILE = "orders.txt";
    private static final String ORDER_ITEMS_FILE = "order_items.txt";
    private static final String PICKUP_SLOTS_FILE = "pickup_slots.txt";
    private static final String INGREDIENTS_FILE = "ingredients.txt";
    private static final String DISCOUNTS_FILE = "discounts.txt";

    // Fallback local testing files
    private static final String FALLBACK_ORDERS_FILE = "SALES DATASET TESTING.txt";
    private static final String FALLBACK_MENU_FILE = "MENU TESTING.txt";
    private static final String LOG_FILE = "ai_log.txt";

    // ==================== 1. Stall Owner: 4 AI Insights Cards (JSON) ====================
    public static String getSalesInsightsJson() {
        try {
            String foodsData = readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE);
            String ordersData = readOptionalFile(ORDERS_FILE, FALLBACK_ORDERS_FILE);
            String itemsData = readOptionalFile(ORDER_ITEMS_FILE, "");
            String slotsData = readOptionalFile(PICKUP_SLOTS_FILE, "");

            String prompt = "You are SmartBite AI Business Analyst for a campus food stall owner.\n"
                    + "Analyze the provided pipe-separated (|) files and return ONLY a valid JSON object (no markdown fences, no extra text) for the 4 Stall Dashboard insight cards.\n\n"
                    + "Rules:\n"
                    + "1. bundleSuggestion: Suggest pairing a top-selling food with a slower-selling drink/side based on order_items.txt and foods.txt. If fewer than 2 orders exist, say: \"Not enough food and drink orders together yet to identify a popular bundle.\"\n"
                    + "2. happyHourSuggestion: Identify quiet hours with lowest bookedOrders from pickup_slots.txt or orders.txt and suggest a time-based promotion. If no orders exist, say: \"No orders were recorded between 9 AM and 5 PM this week. More data is needed to identify quiet hours.\"\n"
                    + "3. slowMovingAlert: Identify foods in foods.txt with the lowest total quantity sold in order_items.txt (exclude Cancelled orders). If no orders exist, say: \"No food sales have been recorded this week yet. Review this after receiving more orders.\"\n"
                    + "4. salesTrendInsight: Summarize revenue (Completed orders in orders.txt), pending order count, and top-performing food category. If no orders exist, say: \"Sales trends will appear when orders have been recorded this week.\"\n"
                    + "5. Keep each value concise (1-2 sentences, max 160 characters).\n\n"
                    + "Exact JSON Output Format:\n"
                    + "{\n"
                    + "  \"bundleSuggestion\": \"...\",\n"
                    + "  \"happyHourSuggestion\": \"...\",\n"
                    + "  \"slowMovingAlert\": \"...\",\n"
                    + "  \"salesTrendInsight\": \"...\"\n"
                    + "}\n\n"
                    + "foods.txt (foodId|name|description|category|price|available|manualAvailable|stockAvailable):\n" + foodsData + "\n\n"
                    + "orders.txt (orderId|userId|pickupSlotId|totalAmount|status|redeemedPoints|earnedPoints|createdAt):\n" + ordersData + "\n\n"
                    + "order_items.txt (orderId|foodId|originalFoodName|originalFoodPrice|quantity|customization|addOnPrice):\n" + itemsData + "\n\n"
                    + "pickup_slots.txt (slotId|date|time|capacity|bookedOrders):\n" + slotsData;

            String response = cleanJsonWrapper(callGeminiAPI(prompt, SALES_API_KEY));
            logInteraction("Stall AI Insights JSON", response);
            return response;
        } catch (Exception e) {
            return "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}";
        }
    }

    // ==================== 2. Stall Owner: 3 Activatable Promotion Cards (JSON) ====================
    public static String getSmartPromotionsJson() {
        try {
            String foodsData = readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE);
            String ordersData = readOptionalFile(ORDERS_FILE, FALLBACK_ORDERS_FILE);
            String itemsData = readOptionalFile(ORDER_ITEMS_FILE, "");
            String discountsData = readOptionalFile(DISCOUNTS_FILE, "");

            String prompt = "You are SmartBite AI Promotion Planner. Generate 3 actionable promotions matching ApiServer /api/promotions.\n"
                    + "Return ONLY a valid JSON array with 3 objects (no markdown fences, no extra text).\n\n"
                    + "Rules:\n"
                    + "1. Card 1 must have type \"item\" targeting the lowest-selling available foodId from foods.txt (percent between 10 and 25, amount 0, itemId \"F001\", itemIds \"\", bundlePrice 0, minSpend 0, maxDiscount 0).\n"
                    + "2. Card 2 must have type \"bundle\" pairing a popular main dish and a drink from foods.txt (percent 0, amount 0, itemId \"\", itemIds \"F001,F002\", bundlePrice slightly lower than combined price, minSpend 0, maxDiscount 0).\n"
                    + "3. Card 3 must have type \"order\" encouraging higher cart size (percent 10, amount 0, itemId \"\", itemIds \"\", bundlePrice 0, minSpend 20.0, maxDiscount 5.0).\n"
                    + "4. Use real foodIds and food names from foods.txt. Avoid duplicating active discounts in discounts.txt.\n\n"
                    + "Exact JSON Output Format:\n"
                    + "[\n"
                    + "  {\"category\":\"Food Discount\",\"badge\":\"15% OFF\",\"title\":\"Slow-Moving Food Promotion\",\"name\":\"...\",\"type\":\"item\",\"percent\":15.0,\"amount\":0.0,\"itemId\":\"F001\",\"itemIds\":\"\",\"bundlePrice\":0.0,\"minSpend\":0.0,\"maxDiscount\":0.0,\"description\":\"...\"},\n"
                    + "  {\"category\":\"Bundle Deal\",\"badge\":\"RM 9.90\",\"title\":\"Smart Bundle Recommendation\",\"name\":\"...\",\"type\":\"bundle\",\"percent\":0.0,\"amount\":0.0,\"itemId\":\"\",\"itemIds\":\"F001,F002\",\"bundlePrice\":9.90,\"minSpend\":0.0,\"maxDiscount\":0.0,\"description\":\"...\"},\n"
                    + "  {\"category\":\"Order Discount\",\"badge\":\"10% OFF\",\"title\":\"Order Value Promotion\",\"name\":\"...\",\"type\":\"order\",\"percent\":10.0,\"amount\":0.0,\"itemId\":\"\",\"itemIds\":\"\",\"bundlePrice\":0.0,\"minSpend\":20.0,\"maxDiscount\":5.0,\"description\":\"...\"}\n"
                    + "]\n\n"
                    + "foods.txt:\n" + foodsData + "\n\n"
                    + "orders.txt:\n" + ordersData + "\n\n"
                    + "order_items.txt:\n" + itemsData + "\n\n"
                    + "discounts.txt:\n" + discountsData;

            String response = cleanJsonWrapper(callGeminiAPI(prompt, SALES_API_KEY));
            logInteraction("Stall Smart Promotions JSON", response);
            return response;
        } catch (Exception e) {
            return "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}";
        }
    }

    // ==================== 3. Stall Owner: SmartBite AI Assistant Chat ====================
    public static String chatWithSellerAssistant(String userQuestion) {
        try {
            String cleanQuestion = (userQuestion == null || userQuestion.trim().isEmpty())
                    ? "Give me a quick summary of today's sales, low stock ingredients, and active promotions."
                    : userQuestion.trim();

            String foodsData = readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE);
            String ordersData = readOptionalFile(ORDERS_FILE, FALLBACK_ORDERS_FILE);
            String itemsData = readOptionalFile(ORDER_ITEMS_FILE, "");
            String ingredientsData = readOptionalFile(INGREDIENTS_FILE, "");
            String discountsData = readOptionalFile(DISCOUNTS_FILE, "");
            String slotsData = readOptionalFile(PICKUP_SLOTS_FILE, "");

            String prompt = "You are SmartBite AI Assistant, a helpful business advisor for a university canteen stall owner.\n"
                    + "Answer the stall owner's question directly, concisely, and accurately using ONLY the provided live store data.\n\n"
                    + "Rules:\n"
                    + "1. Reference real numbers, dish names, stock quantities (flag any ingredient where quantity <= reorderLevel), order counts, or active discounts from the files.\n"
                    + "2. Do not expose raw internal IDs unless helpful, and keep the tone friendly, practical, and concise (2-4 short sentences).\n"
                    + "3. Output plain text only (no markdown headings or code blocks).\n\n"
                    + "Store Data:\n"
                    + "--- foods.txt ---\n" + foodsData + "\n"
                    + "--- orders.txt ---\n" + ordersData + "\n"
                    + "--- order_items.txt ---\n" + itemsData + "\n"
                    + "--- ingredients.txt (ingredientId|name|quantity|unit|reorderLevel) ---\n" + ingredientsData + "\n"
                    + "--- discounts.txt ---\n" + discountsData + "\n"
                    + "--- pickup_slots.txt ---\n" + slotsData + "\n\n"
                    + "Stall Owner Question: " + cleanQuestion;

            String response = callGeminiAPI(prompt, SALES_API_KEY);
            logInteraction("Seller Chat (" + cleanQuestion + ")", response);
            return response;
        } catch (Exception e) {
            return "Sorry, SmartBite AI Assistant is currently unavailable: " + e.getMessage();
        }
    }

    // ==================== 4. Student: Budget & Taste Food Recommendation ====================
    public static String getFoodRecommendation(double budget, String preference) {
        try {
            String menuData = readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE);
            String cleanPref = (preference == null || preference.trim().isEmpty()) ? "Any" : preference.trim();

            String prompt = "You are an AI Canteen Food Recommender for university students. Recommend suitable food items strictly from the provided Canteen Menu based on the student's budget and preference.\n\n"
                    + "Rules:\n"
                    + "1. Only recommend available items (if 8-column foods.txt format is used, column 6 'available' must be true). Do not invent dishes or prices, and do NOT include FoodID (e.g., F001) in the output.\n"
                    + "2. Check every row's price carefully: strictly exclude any item whose price > Budget (every recommended item's price MUST be <= Budget).\n"
                    + "3. If Preference is NOT \"Any\", ONLY recommend items whose Category strictly matches the Preference. Do NOT mix in other categories. If Preference is \"Any\", prioritize Rice or Noodles within the budget.\n"
                    + "4. ONLY if zero items match both the Preference and Budget:\n"
                    + "   - First line MUST be: Sorry, there are no " + cleanPref + " items available within your RM" + String.format("%.2f", budget) + " budget. Here are the closest affordable food alternatives from the menu:\n"
                    + "   - Then recommend up to 3 closest affordable FOOD items within the Budget (prioritize solid food categories like Bread/Noodles/Rice over Drink unless Preference is Drink).\n"
                    + "5. Sort all valid matching items by price from highest to lowest (closest to the student's Budget first), then recommend up to 3 items using the exact numbered format below.\n"
                    + "6. Output ONLY the fallback message (if triggered) and the numbered list. Do NOT include any thinking steps, notes, explanations, or self-corrections.\n\n"
                    + "Output Format (list up to 3 matching items):\n"
                    + "1. <FoodItem> - RM<UnitPrice>\n"
                    + "2. <FoodItem> - RM<UnitPrice>\n"
                    + "3. <FoodItem> - RM<UnitPrice>\n\n"
                    + "Canteen Menu:\n"
                    + menuData + "\n\n"
                    + "Student Input:\n"
                    + "- Budget: RM" + String.format("%.2f", budget) + "\n"
                    + "- Preference: " + cleanPref;

            String response = callGeminiAPI(prompt, RECOMMEND_API_KEY);
            logInteraction("Food Recommendation (RM" + String.format("%.2f", budget) + ", " + cleanPref + ")", response);
            return response;
        } catch (Exception e) {
            return "Error generating food recommendation: " + e.getMessage();
        }
    }

    // 兼容 ApiServer 第 1812 行的实时订单字符串分析接口
    public static String getSalesAnalysis(String salesDataset) {
        try {
            if (salesDataset == null || salesDataset.trim().isEmpty()) {
                return getSalesInsightsJson();
            }
            String foodsData = readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE);
            String prompt = "You are SmartBite AI Business Analyst for a campus food stall owner.\n"
                    + "Analyze the live order dataset below and return concise, actionable insights (top-selling items, slow-moving items, peak hours, and bundle/promotion suggestions) in clear plain text using RM currency.\n\n"
                    + "Menu:\n" + foodsData + "\n\n"
                    + "Live Orders Dataset:\n" + salesDataset;
            String response = callGeminiAPI(prompt, SALES_API_KEY);
            logInteraction("Live Sales Analysis", response);
            return response;
        } catch (Exception e) {
            return "Error analyzing sales: " + e.getMessage();
        }
    }

    // 兼容 ApiServer 第 1945 行的 3 参数学生推荐接口
    public static String getFoodRecommendation(double budget, String preference, String liveMenuData) {
        try {
            String menuData = (liveMenuData == null || liveMenuData.trim().isEmpty())
                    ? readOptionalFile(FOODS_FILE, FALLBACK_MENU_FILE)
                    : liveMenuData;
            String cleanPref = (preference == null || preference.trim().isEmpty()) ? "Any" : preference.trim();

            String prompt = "You are an AI Canteen Food Recommender for university students. Recommend suitable food items strictly from the provided Canteen Menu based on the student's budget and preference.\n\n"
                    + "Rules:\n"
                    + "1. Only recommend available items. Do not invent dishes or prices, and do NOT include FoodID (e.g., F001) in the output.\n"
                    + "2. Strictly exclude any item whose price > Budget (every recommended item's price MUST be <= Budget).\n"
                    + "3. If Preference is NOT \"Any\", ONLY recommend items whose Category strictly matches the Preference. If Preference is \"Any\", prioritize Rice or Noodles within the budget.\n"
                    + "4. ONLY if zero items match both the Preference and Budget:\n"
                    + "   - First line MUST be: Sorry, there are no " + cleanPref + " items available within your RM" + String.format("%.2f", budget) + " budget. Here are the closest affordable food alternatives from the menu:\n"
                    + "   - Then recommend up to 3 closest affordable FOOD items within the Budget.\n"
                    + "5. Sort valid matching items by price from highest to lowest, then recommend up to 3 items using the exact numbered format below.\n"
                    + "6. Output ONLY the fallback message (if triggered) and the numbered list.\n\n"
                    + "Output Format:\n"
                    + "1. <FoodItem> - RM<UnitPrice>\n"
                    + "2. <FoodItem> - RM<UnitPrice>\n"
                    + "3. <FoodItem> - RM<UnitPrice>\n\n"
                    + "Canteen Menu:\n" + menuData + "\n\n"
                    + "Student Input:\n"
                    + "- Budget: RM" + String.format("%.2f", budget) + "\n"
                    + "- Preference: " + cleanPref;

            String response = callGeminiAPI(prompt, RECOMMEND_API_KEY);
            logInteraction("Food Recommendation 3-Args (RM" + String.format("%.2f", budget) + ", " + cleanPref + ")", response);
            return response;
        } catch (Exception e) {
            return "Error generating food recommendation: " + e.getMessage();
        }
    }

    // ==================== 5. Raw HTTP Requests (Plain Arrays + Counters Only) ====================
    private static String callGeminiAPI(String promptText, String rawApiKey) throws Exception {
        String apiKey = (rawApiKey == null) ? "" : rawApiKey.trim();
        if (apiKey.isEmpty() || apiKey.startsWith("YOUR_")) {
            String envKey = System.getenv("GEMINI_API_KEY");
            if (envKey != null && !envKey.trim().isEmpty()) {
                apiKey = envKey.trim();
            } else {
                throw new IllegalStateException("Please set GEMINI_API_KEY or paste your Gemini API Key in AIHelper.java!");
            }
        }

        String[] modelsToTry = new String[MAX_MODELS];
        int modelsToTryCount = 0;

        for (int i = 0; i < PREFERRED_MODELS.length; i++) {
            String m = PREFERRED_MODELS[i];
            if (!containsModel(modelsToTry, modelsToTryCount, m) && modelsToTryCount < modelsToTry.length) {
                modelsToTry[modelsToTryCount++] = m;
            }
        }

        String lastError = "Unknown error";

        for (int i = 0; i < modelsToTryCount; i++) {
            String model = modelsToTry[i];
            ApiResult result = trySendRequestWithFallbackConfig(promptText, apiKey, model);
            if (result.statusCode == 200) {
                return extractTextFromResponse(result.body);
            }
            if (result.statusCode == 429) {
                return "API rate limit reached (429 Too Many Requests). Please wait 1 minute and try again.";
            }
            lastError = "Model " + model + " -> " + result.body;
        }

        String[] discoveredModels = new String[MAX_MODELS];
        int discoveredCount = fetchAvailableFlashModels(apiKey, discoveredModels);

        for (int i = 0; i < discoveredCount; i++) {
            String model = discoveredModels[i];
            if (containsModel(modelsToTry, modelsToTryCount, model)) {
                continue;
            }
            ApiResult result = trySendRequestWithFallbackConfig(promptText, apiKey, model);
            if (result.statusCode == 200) {
                return extractTextFromResponse(result.body);
            }
            if (result.statusCode == 429) {
                return "API rate limit reached (429 Too Many Requests). Please wait 1 minute and try again.";
            }
            lastError = "Model " + model + " -> " + result.body;
        }

        throw new RuntimeException("All available Flash models are currently busy. Last error: " + lastError);
    }

    private static boolean containsModel(String[] array, int count, String target) {
        for (int i = 0; i < count; i++) {
            if (array[i] != null && array[i].equals(target)) {
                return true;
            }
        }
        return false;
    }

    private static ApiResult trySendRequestWithFallbackConfig(String promptText, String apiKey, String modelName) {
        ApiResult res = sendRawRequest(promptText, apiKey, modelName, true);
        if (res.statusCode == 400 && res.body.contains("thinking")) {
            res = sendRawRequest(promptText, apiKey, modelName, false);
        }
        return res;
    }

    private static ApiResult sendRawRequest(String promptText, String apiKey, String modelName, boolean enableThinking) {
        try {
            URL url = URI.create(BASE_URL + modelName + ":generateContent?key=" + apiKey).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(60000);
            conn.setDoOutput(true);

            String genConfig = enableThinking
                    ? "\"generationConfig\":{\"temperature\":0.0,\"thinkingConfig\":{\"thinkingBudget\":1024}}"
                    : "\"generationConfig\":{\"temperature\":0.0}";

            String jsonInput = "{\"contents\":[{\"parts\":[{\"text\":\"" + escapeJson(promptText) + "\"}]}]," + genConfig + "}";

            try (OutputStream os = conn.getOutputStream()) {
                byte[] inputBytes = jsonInput.getBytes(StandardCharsets.UTF_8);
                os.write(inputBytes, 0, inputBytes.length);
            }

            int statusCode = conn.getResponseCode();
            InputStream stream = (statusCode >= 200 && statusCode < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            StringBuilder rawResponse = new StringBuilder();
            if (stream != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        rawResponse.append(line);
                    }
                }
            }

            return new ApiResult(statusCode, rawResponse.toString());
        } catch (Exception e) {
            return new ApiResult(-1, e.getMessage());
        }
    }

    private static int fetchAvailableFlashModels(String apiKey, String[] candidates) {
        int candidateCount = 0;
        try {
            URL url = URI.create("https://generativelanguage.googleapis.com/v1beta/models?key=" + apiKey).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);

            if (conn.getResponseCode() != 200) {
                return candidateCount;
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }

            String json = sb.toString();
            int pos = 0;

            while (true) {
                int nameKey = json.indexOf("\"name\"", pos);
                if (nameKey == -1) break;

                int modelPrefix = json.indexOf("models/", nameKey);
                if (modelPrefix == -1) break;

                int start = modelPrefix + 7;
                int end = json.indexOf('"', start);
                if (end == -1) break;

                String modelId = json.substring(start, end);
                int nextNameKey = json.indexOf("\"name\"", end);
                String section = (nextNameKey == -1) ? json.substring(nameKey) : json.substring(nameKey, nextNameKey);

                if (section.contains("\"generateContent\"")
                        && modelId.contains("flash")
                        && !modelId.contains("image")
                        && !modelId.contains("audio")
                        && !modelId.contains("tts")
                        && !modelId.contains("embedding")
                        && !modelId.contains("live")) {
                    if (candidateCount < candidates.length) {
                        if (!modelId.contains("lite")) {
                            for (int j = candidateCount; j > 0; j--) {
                                candidates[j] = candidates[j - 1];
                            }
                            candidates[0] = modelId;
                            candidateCount++;
                        } else {
                            candidates[candidateCount++] = modelId;
                        }
                    }
                }
                pos = end + 1;
            }
        } catch (Exception ignored) {
        }
        return candidateCount;
    }

    private static class ApiResult {
        final int statusCode;
        final String body;

        ApiResult(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }
    }

    // ==================== 6. File Helpers, JSON Escaping & Parsing ====================
    private static String readOptionalFile(String primaryPath, String fallbackPath) throws Exception {
        File primary = new File(primaryPath);
        if (primary.exists() && primary.isFile()) {
            return Files.readString(primary.toPath(), StandardCharsets.UTF_8);
        }
        if (fallbackPath != null && !fallbackPath.isEmpty()) {
            File fallback = new File(fallbackPath);
            if (fallback.exists() && fallback.isFile()) {
                return Files.readString(fallback.toPath(), StandardCharsets.UTF_8);
            }
        }
        return "(No records yet)";
    }

    private static String cleanJsonWrapper(String text) {
        if (text == null) return "{}";
        String trimmed = text.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7).trim();
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3).trim();
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3).trim();
        }
        return trimmed;
    }

    public static String escapeJson(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static String extractTextFromResponse(String json) {
        StringBuilder finalResult = new StringBuilder();
        int searchIndex = 0;

        while (true) {
            int keyIndex = json.indexOf("\"text\"", searchIndex);
            if (keyIndex == -1) break;

            int colonIndex = json.indexOf(':', keyIndex + 6);
            if (colonIndex == -1) break;

            int startQuote = json.indexOf('"', colonIndex + 1);
            if (startQuote == -1) break;

            StringBuilder unescaped = new StringBuilder();
            int i = startQuote + 1;
            while (i < json.length()) {
                char c = json.charAt(i);
                if (c == '\\' && i + 1 < json.length()) {
                    char next = json.charAt(i + 1);
                    switch (next) {
                        case '"':  unescaped.append('"');  i += 2; break;
                        case '\\': unescaped.append('\\'); i += 2; break;
                        case '/':  unescaped.append('/');  i += 2; break;
                        case 'b':  unescaped.append('\b'); i += 2; break;
                        case 'f':  unescaped.append('\f'); i += 2; break;
                        case 'n':  unescaped.append('\n'); i += 2; break;
                        case 'r':  unescaped.append('\r'); i += 2; break;
                        case 't':  unescaped.append('\t'); i += 2; break;
                        case 'u':
                            if (i + 5 < json.length()) {
                                String hex = json.substring(i + 2, i + 6);
                                unescaped.append((char) Integer.parseInt(hex, 16));
                                i += 6;
                            } else {
                                i += 2;
                            }
                            break;
                        default:
                            unescaped.append(next);
                            i += 2;
                    }
                } else if (c == '"') {
                    break;
                } else {
                    unescaped.append(c);
                    i++;
                }
            }

            int objStart = json.lastIndexOf('{', keyIndex);
            int j = i + 1;
            boolean inStr = false;
            while (j < json.length()) {
                char ch = json.charAt(j);
                if (ch == '\\' && inStr) {
                    j += 2;
                    continue;
                }
                if (ch == '"') {
                    inStr = !inStr;
                } else if (!inStr && ch == '}') {
                    break;
                }
                j++;
            }

            String partObj = (objStart != -1 && j < json.length()) ? json.substring(objStart, j + 1) : "";
            boolean isThoughtPart = partObj.contains("\"thought\": true") || partObj.contains("\"thought\":true");

            if (!isThoughtPart) {
                finalResult.append(unescaped);
            }
            searchIndex = i + 1;
        }

        String output = finalResult.toString().trim();
        return output.isEmpty() ? "Unable to parse AI response. Raw: " + json : output;
    }

    private static void logInteraction(String featureName, String output) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String entry = "=== [" + timestamp + "] " + featureName + " ===\n" + output + "\n\n";
            Files.writeString(Path.of(LOG_FILE), entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
    }

    // ==================== 7. Standalone Test Entry ====================
    public static void main(String[] args) {
        System.out.println("1. Stall AI Insights JSON:");
        System.out.println(getSalesInsightsJson());

        System.out.println("\n2. Stall Smart Promotions JSON:");
        System.out.println(getSmartPromotionsJson());

        System.out.println("\n3. Seller Assistant Chat:");
        System.out.println(chatWithSellerAssistant("Which items are selling slowly and what stock is low?"));

        System.out.println("\n4. Student Food Recommendation (RM2.00, Rice):");
        System.out.println(getFoodRecommendation(2.00, "Rice"));
    }
}