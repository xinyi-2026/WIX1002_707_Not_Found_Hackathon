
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

    public AIRecommendationEngine(String insightTitle) {
        this.insightTitle = insightTitle;
    }

    public abstract String buildPrompt(
            FoodManager foodManager,
            OrderManager orderManager,
            PickupManager pickupManager)
            throws InsufficientSalesDataException;

    public abstract String executeAnalysis(
            FoodManager foodManager,
            OrderManager orderManager,
            PickupManager pickupManager)
            throws InsufficientSalesDataException;

    public String getInsightTitle() {
        return insightTitle;
    }

    // Read the same API key used by AiHelper.
    private String loadApiKey() {

        String key = System.getenv("GEMINI_API_KEY");

        if (key != null && !key.trim().isEmpty()) {
            return key.trim();
        }

        File config = new File("config.txt");

        if (!config.exists()) {
            System.err.println("config.txt not found!");
            return "";
        }

        try (BufferedReader reader =
                new BufferedReader(new FileReader(config))) {

            String line;

            while ((line = reader.readLine()) != null) {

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

    protected String callGeminiApi(String promptText) {

        String key = loadApiKey();

        if (key.isEmpty()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY is not configured on the Java backend.");
        }

        HttpURLConnection conn = null;

        try {

            URL url = new URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent");

            conn = (HttpURLConnection) url.openConnection();

            conn.setRequestMethod("POST");
            conn.setRequestProperty(
                    "Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("x-goog-api-key", key);

            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setDoOutput(true);

            String escapedPrompt = promptText
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\r", "")
                    .replace("\n", "\\n");

            String payload =
                "{\"contents\":[{\"parts\":[{\"text\":\""
                + escapedPrompt
                + "\"}]}]}";

            try (OutputStream output = conn.getOutputStream()) {
                output.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();

            InputStream stream = status >= 200 && status < 300
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            StringBuilder response = new StringBuilder();

            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                stream, StandardCharsets.UTF_8))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
            }

            if (status < 200 || status >= 300) {
                System.err.println(
                    "Gemini HTTP Error " + status + ": "
                    + response
                );
                throw new IllegalStateException(
                        "Gemini API returned HTTP " + status + ".");
            }

            String generatedText =
                    extractTextFromGeminiJson(response.toString());
            if (generatedText == null || generatedText.trim().isEmpty()) {
                throw new IllegalStateException(
                        "Gemini API returned no generated text.");
            }
            return generatedText;

        } catch (IllegalStateException e) {
            throw e;

        } catch (Exception e) {

            System.err.println(
                    "Gemini API connection failed: " + e.getMessage());

            throw new IllegalStateException(
                    "Gemini API request failed. Check backend network access and logs.", e);

        } finally {

            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String extractTextFromGeminiJson(String json) {

        String marker = "\"text\":";
        int idx = json.indexOf(marker);

        if (idx == -1) {
            return null;
        }

        int startQuote = json.indexOf(
                "\"", idx + marker.length());

        if (startQuote == -1) {
            return null;
        }

        StringBuilder result = new StringBuilder();
        boolean escaped = false;

        for (int i = startQuote + 1; i < json.length(); i++) {

            char c = json.charAt(i);

            if (escaped) {

                if (c == 'n') {
                    result.append('\n');
                } else if (c == 'r') {
                    result.append('\r');
                } else if (c == 't') {
                    result.append('\t');
                } else {
                    result.append(c);
                }

                escaped = false;

            } else if (c == '\\') {

                escaped = true;

            } else if (c == '"') {

                return result.toString().trim();

            } else {

                result.append(c);
            }
        }

        return null;
    }
}
