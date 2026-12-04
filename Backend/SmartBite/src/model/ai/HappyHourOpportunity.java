package model.ai;

import model.food.FoodManager;
import model.order.Order;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.pickup.PickupSlot;
import model.exceptions.InsufficientSalesDataException;

public class HappyHourOpportunity extends AIRecommendationEngine {

    public HappyHourOpportunity() {
        super("Happy Hour Opportunity");
    }

    @Override
    public String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        if (orderManager.getCount() == 0) {
            throw new InsufficientSalesDataException("No order records available to evaluate peak and off-peak hours.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI Canteen Sales Analyst. Analyze the provided pipe-separated (|) canteen order dataset to identify peak and quiet dining hours.\n");
        sb.append("Rules:\n");
        sb.append("Identify peak pickup hours and quiet off-peak hours between 9 AM and 4 PM (do NOT include raw IDs like OrderID, UserID, or SlotID in your output).\n");
        sb.append("Consider OrderStatus when reviewing sales (exclude Cancelled orders from active demand, and note Pending/Confirmed orders).\n");
        sb.append("Put \"Traffic Analysis:\" and \"Promotion Recommendation:\" on their own separate lines, and place every sentence on its own new line directly underneath them (one sentence per line, without bullet points). Keep each sentence concise.\n");
        sb.append("Strictly follow the exact Output Format below without any introductory or concluding text.\n");
        sb.append("Output Format:\n");
        sb.append("Peak Hour: <Hour Range> (<Total Orders> orders, RM <Total Revenue>)\n");
        sb.append("Quiet Window: <Hour Range> (<Total Orders> orders, RM <Total Revenue>)\n");
        sb.append("Traffic Analysis:\n");
        sb.append("<Sentence 1: Peak pickup hour concentration>\n");
        sb.append("<Sentence 2: Off-peak quiet hours between 9 AM and 4 PM>\n");
        sb.append("<Sentence 3: Pending/Confirmed vs Cancelled orders note>\n");
        sb.append("Promotion Recommendation:\n");
        sb.append("<Sentence 1: Happy Hour discount targeting the quietest afternoon hours>\n");
        sb.append("<Sentence 2: Off-peak beverage or snack deal to attract student foot traffic>\n\n");
        sb.append("Dataset:\n");

        for (int i = 0; i < orderManager.getCount(); i++) {
            Order o = orderManager.getOrder(i);
            PickupSlot slot = pickupManager.getSlot(o.getPickupSlotId());
            String timeStr = (slot != null) ? slot.getTime() : "12:00-12:15";
            sb.append(timeStr).append("|").append(o.getTotalAmount()).append("|").append(o.getStatus()).append("\n");
        }
        return sb.toString();
    }

    @Override
    public String executeAnalysis(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        String prompt = buildPrompt(foodManager, orderManager, pickupManager);

String aiResponse = callGeminiApi(prompt);
if (aiResponse != null && !aiResponse.isEmpty()) return aiResponse;
        int[] hourOrders = new int[24];
        double[] hourRev = new double[24];
        int activePending = 0;
        int cancelled = 0;

        for (int i = 0; i < orderManager.getCount(); i++) {
            Order o = orderManager.getOrder(i);
            if ("Cancelled".equalsIgnoreCase(o.getStatus())) {
                cancelled++;
                continue;
            }
            if ("Pending".equalsIgnoreCase(o.getStatus()) || "Confirmed".equalsIgnoreCase(o.getStatus())) {
                activePending++;
            }

            int hour = extractPickupHour(o.getPickupSlotId(), pickupManager);
            hourOrders[hour]++;
            hourRev[hour] += o.getTotalAmount();
        }

        int peakHour = 9, quietHour = 9;
        for (int h = 10; h <= 16; h++) {
            if (hourOrders[h] > hourOrders[peakHour]) peakHour = h;
            if (hourOrders[h] < hourOrders[quietHour]) quietHour = h;
        }

        return String.format(
            "Peak Hour: %02d:00 - %02d:59 (%d orders, RM %.2f)\n" +
            "Quiet Window: %02d:00 - %02d:59 (%d orders, RM %.2f)\n" +
            "Traffic Analysis:\n" +
            "Pickup demand peaks between %02d:00 and %02d:59 with %d active order(s) generating RM %.2f.\n" +
            "The quietest window between 9 AM and 4 PM is %02d:00 - %02d:59 with %d order(s) recorded.\n" +
            "There are %d Pending/Confirmed order(s) in active demand, while %d Cancelled order(s) were excluded.\n" +
            "Promotion Recommendation:\n" +
            "Launch a Happy Hour 15%% discount for pickup slots between %02d:00 and %02d:59 to attract off-peak students.\n" +
            "Offer a discounted drink add-on during afternoon quiet hours to smooth out kitchen order volume.",
            peakHour, peakHour, hourOrders[peakHour], hourRev[peakHour],
            quietHour, quietHour, hourOrders[quietHour], hourRev[quietHour],
            peakHour, peakHour, hourOrders[peakHour], hourRev[peakHour],
            quietHour, quietHour, hourOrders[quietHour],
            activePending, cancelled,
            quietHour, quietHour
        );
    }

    private int extractPickupHour(String slotId, PickupManager pm) {
        try {
            PickupSlot slot = pm.getSlot(slotId);
            if (slot != null && slot.getTime() != null) {
                String t = slot.getTime().trim();
                int colonIdx = t.indexOf(':');
                int hour = (colonIdx > 0)
                        ? Integer.parseInt(t.substring(0, colonIdx))
                        : (t.length() >= 2 ? Integer.parseInt(t.substring(0, 2)) : 12);
                if (hour >= 0 && hour <= 23) return hour;
            }
            if (slotId != null && slotId.startsWith("P2026") && slotId.length() >= 11) {
                int slotNum = Integer.parseInt(slotId.substring(9, 11));
                int hour = (9 * 60 + (slotNum - 1) * 15) / 60;
                if (hour >= 0 && hour <= 23) return hour;
            }
        } catch (NumberFormatException ignored) {
            
        }
        return 12;
    }
}