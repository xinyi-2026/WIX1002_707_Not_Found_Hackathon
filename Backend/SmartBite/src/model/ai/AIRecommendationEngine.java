package model.ai;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import model.food.FoodManager;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public abstract class AIRecommendationEngine {
    protected String insightTitle;

    private static final String API_KEY = "YOUR_API_KEY_HERE";    // PUT YOUR API KEY

    public AIRecommendationEngine(String insightTitle) {
        this.insightTitle = insightTitle;
    }

    public abstract String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException;

    public abstract String executeAnalysis(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException;

    public String getInsightTitle() {
        return insightTitle;
    }

    protected String callGeminiApi(String promptText) {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.trim().isEmpty()) {
            key = API_KEY;
        }
        if (key == null || key.equals("YOUR_API_KEY_HERE") || key.trim().isEmpty()) {      // PUT YOUR API KEY
            return null; 
        }

        try {
            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + key);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);

            String escapedPrompt = promptText.replace("\\", "\\\\")
                                             .replace("\"", "\\\"")
                                             .replace("\r", "")
                                             .replace("\n", "\\n");
            String payload = "{\"contents\":[{\"parts\":[{\"text\":\"" + escapedPrompt + "\"}]}]}";

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() != 200) {
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
            }

            return extractTextFromGeminiJson(response.toString());

        } catch (Exception e) {
            System.err.println("Gemini API call failed, using local fallback: " + e.getMessage());
            return null;
        }
    }

    private String extractTextFromGeminiJson(String json) {
        String marker = "\"text\":";
        int idx = json.indexOf(marker);
        if (idx == -1) return null;

        int startQuote = json.indexOf("\"", idx + marker.length());
        if (startQuote == -1) return null;

        StringBuilder sb = new StringBuilder();
        boolean escaped = false;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') sb.append('\n');
                else if (c == 'r') {}
                else if (c == 't') sb.append('\t');
                else sb.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                return sb.toString().trim();
            } else {
                sb.append(c);
            }
        }
        return null;
    }
}