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

    private static final String SALES_API_KEY = "YOUR_API_KEY_HERE";    //Put your api key

    private static final String RECOMMEND_API_KEY = "YOUR_API_KEY_HERE";        //Put your api key

    private static final String[] PREFERRED_MODELS = {
        "gemini-flash-latest",
        "gemini-flash-lite-latest"
    };

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String ORDERS_FILE = "SALES DATASET TESTING.txt";
    private static final String MENU_FILE = "MENU TESTING.txt";
    private static final String LOG_FILE = "ai_log.txt";

    // ==================== 1. Seller ：Sales Analysis And Promotion Recommendation ====================
    public static String getSalesAnalysis() {
        try {
            String ordersData = readFileContent(ORDERS_FILE);

            String prompt = "You are an AI Canteen Sales Analyst. Analyze the provided pipe-separated (|) canteen order dataset and generate a concise business summary and actionable promotion recommendation for the canteen owner.\n\n"
                    + "Rules:\n"
                    + "1. Carefully count every single data row in the dataset and accurately sum the Quantity and total revenue (RM) for each FoodItem (do NOT include raw IDs like OrderID, UserID, or FoodID in your output).\n"
                    + "2. Identify peak and off-peak dining hours based on OrderTime.\n"
                    + "3. Consider OrderStatus when reviewing sales (briefly note the exact count of Pending orders, while calculating overall item demand across all rows).\n"
                    + "4. Provide practical promotion recommendations targeting slow-moving items and off-peak hours.\n"
                    + "5. Put \"Sales Analysis:\" and \"Promotion Recommendation:\" on their own separate lines, and place every sentence on its own new line directly underneath them (one sentence per line, without bullet points). Keep each sentence concise.\n"
                    + "6. Strictly follow the exact Output Format below without any introductory, thinking, or concluding text.\n\n"
                    + "Output Format:\n"
                    + "Best-selling Food: <FoodItem> (<Total Units> units, RM <Total Revenue>)\n"
                    + "Lowest-selling Food: <FoodItem> (<Total Units> units, RM <Total Revenue>)\n\n"
                    + "Sales Analysis:\n"
                    + "<Sentence 1: Identify exact peak dining hours and off-peak hours WITH specific clock time ranges from the order timestamps (e.g., 12:00 PM - 2:00 PM and 6:00 PM - 8:00 PM vs 2:00 PM - 5:00 PM).>\n"
                    + "<Sentence 2: Top and bottom revenue drivers>\n"
                    + "<Sentence 3: Pending orders note>\n\n"
                    + "Promotion Recommendation:\n"
                    + "<Sentence 1: Combo recommendation for slow-moving items during off-peak hours>\n"
                    + "<Sentence 2: Discount recommendation to boost low-demand items>\n\n"
                    + "Sales Dataset (orders.txt):\n"
                    + ordersData;

            String response = callGeminiAPI(prompt, SALES_API_KEY);
            logInteraction("Sales Analysis", response);
            return response;

        } catch (Exception e) {
            return "Error generating sales analysis: " + e.getMessage();
        }
    }

    // ==================== 2. Student ：Budget And Taste-Based Food Recommendation ====================
    public static String getFoodRecommendation(double budget, String preference) {
        try {
            String menuData = readFileContent(MENU_FILE);
            String cleanPref = (preference == null || preference.trim().isEmpty()) ? "Any" : preference.trim();

            String prompt = "You are an AI Canteen Food Recommender for university students. Recommend suitable food items strictly from the provided Canteen Menu based on the student's budget and preference.\n\n"
                    + "Rules:\n"
                    + "1. Only recommend items from the provided Canteen Menu. Do not invent dishes or prices, and do NOT include FoodID (e.g., F001) in the output.\n"
                    + "2. Check every row's UnitPrice carefully: strictly exclude any item whose UnitPrice > Budget (every recommended item's UnitPrice MUST be <= Budget).\n"
                    + "3. If Preference is NOT \"Any\", ONLY recommend items whose Category strictly matches the Preference. Do NOT mix in other categories. If Preference is \"Any\", prioritize Rice or Noodles within the budget.\n"
                    + "4. ONLY if zero items match both the Preference and Budget:\n"
                    + "   - First line MUST be: Sorry, there are no " + cleanPref + " items available within your RM" + String.format("%.2f", budget) + " budget. Here are the closest affordable food alternatives from the menu:\n"
                    + "   - Then recommend up to 3 closest affordable FOOD items within the Budget (prioritize solid food categories like Bread/Noodles/Rice over Drink unless Preference is Drink).\n"
                    + "5. Sort all valid matching items by UnitPrice from highest to lowest (closest to the student's Budget first), then recommend up to 3 items using the exact numbered format below.\n"
                    + "6. Output ONLY the fallback message (if triggered) and the numbered list. Do NOT include any thinking steps, notes, explanations, or self-corrections.\n\n"
                    + "Output Format (list up to 3 matching items):\n"
                    + "1. <FoodItem> - RM<UnitPrice>\n"
                    + "2. <FoodItem> - RM<UnitPrice>\n"
                    + "3. <FoodItem> - RM<UnitPrice>\n\n"
                    + "Canteen Menu (menu.txt):\n"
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

    // ====================3. Raw HTTP Requests (Thinking Reasoning Enabled + Auto Model Switching)====================

    private static String callGeminiAPI(String promptText, String rawApiKey) throws Exception {
        String apiKey = (rawApiKey == null) ? "" : rawApiKey.trim();
        if (apiKey.isEmpty() || apiKey.startsWith("YOUR_")) {
            throw new IllegalStateException("Please paste your Gemini API Key at the top of AIHelper.java!");
        }

        String[] modelsToTry = new String[PREFERRED_MODELS.length];
        int modelsToTryCount = 0;
        for (String m : PREFERRED_MODELS) {
            if (!containsModel(modelsToTry, modelsToTryCount, m)) {
                modelsToTry[modelsToTryCount] = m;
                modelsToTryCount++;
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

        String[] discoveredModels = new String[64];
        int candidateCount = fetchAvailableFlashModels(apiKey, discoveredModels);

        for (int i = 0; i < candidateCount; i++) {
            String model = discoveredModels[i];
            if (containsModel(modelsToTry, modelsToTryCount, model)) continue;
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

    private static boolean containsModel(String[] arr, int count, String model) {
        for (int i = 0; i < count; i++) {
            if (arr[i].equals(model)) {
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
                return 0;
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
                            // Prioritize non-lite models at index 0 by shifting existing elements right.
                            for (int j = candidateCount; j > 0; j--) {
                                candidates[j] = candidates[j - 1];
                            }
                            candidates[0] = modelId;
                            candidateCount++;
                        } else {
                            candidates[candidateCount] = modelId;
                            candidateCount++;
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

    // ==================== 4. Helpers: File Read/Write, JSON Escaping & Parsing ====================
    private static String readFileContent(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IllegalStateException("File not found: " + file.getAbsolutePath());
        }
        return Files.readString(file.toPath(), StandardCharsets.UTF_8);
    }

    private static String escapeJson(String text) {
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
            if (keyIndex == -1) {
                break;
            }

            int colonIndex = json.indexOf(':', keyIndex + 6);
            if (colonIndex == -1) {
                break;
            }

            int startQuote = json.indexOf('"', colonIndex + 1);
            if (startQuote == -1) {
                break;
            }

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

            //Locate current part object bounds, exclude "thought": true drafts, and join all final response chunks.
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

    // ==================== 5. Standalone Test Entry ====================
    public static void main(String[] args) {
        System.out.println("Testing Feature 1: Canteen Sales Analysis...");
        System.out.println("--------------------------------------------------");
        System.out.println(getSalesAnalysis());

        System.out.println("\nTesting Feature 2: Student Food Recommendation (RM5.00, Noodles)...");
        System.out.println("--------------------------------------------------");
        System.out.println(getFoodRecommendation(5.00, "Noodles"));
    }
}
