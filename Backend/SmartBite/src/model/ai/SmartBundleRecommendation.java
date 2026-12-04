package model.ai;

import model.food.FoodManager;
import model.order.Order;
import model.order.OrderItem;
import model.order.OrderManager;
import model.pickup.PickupManager;
import model.exceptions.InsufficientSalesDataException;

public class SmartBundleRecommendation extends AIRecommendationEngine {

    public SmartBundleRecommendation() {
        super("Smart Bundle Recommendation");
    }

    @Override
    public String buildPrompt(FoodManager foodManager, OrderManager orderManager, PickupManager pickupManager)
            throws InsufficientSalesDataException {
        if (orderManager.getCount() == 0 || foodManager.getCount() < 2) {
            throw new InsufficientSalesDataException("Insufficient orders or menu items for bundle analysis.");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI Canteen Sales Analyst. Analyze the provided pipe-separated (|) canteen order dataset and generate a concise bundle summary and actionable promotion recommendation.\n");
        sb.append("Rules:\n");
        sb.append("Identify pairs of FoodItems ordered together under the same OrderID (do NOT include raw IDs like OrderID, UserID, or FoodID in your output).\n");
        sb.append("Exclude Cancelled orders when calculating valid bundle demand, and briefly note Confirmed/Pending orders.\n");
        sb.append("Put \"Bundle Analysis:\" and \"Promotion Recommendation:\" on their own separate lines, and place every sentence on its own new line directly underneath them (one sentence per line, without bullet points). Keep each sentence concise.\n");
        sb.append("Strictly follow the exact Output Format below without any introductory or concluding text.\n");
        sb.append("Output Format:\n");
        sb.append("Top Paired Items: <FoodItem 1> & <FoodItem 2> (<Co-occurrence Count> orders, RM <Combined Revenue>)\n");
        sb.append("Bundle Analysis:\n");
        sb.append("<Sentence 1: Most frequent item pairing observed in multi-item orders>\n");
        sb.append("<Sentence 2: Revenue contribution and Confirmed/Pending order status note>\n");
        sb.append("Promotion Recommendation:\n");
        sb.append("<Sentence 1: Combo deal recommendation for top paired items>\n");
        sb.append("<Sentence 2: Cross-selling recommendation pairing popular mains with drinks or snacks>\n\n");
        sb.append("Dataset:\n");

        for (int i = 0; i < orderManager.getCount(); i++) {
            Order o = orderManager.getOrder(i);
            OrderItem[] items = o.getItems();
            for (int j = 0; j < o.getItemCount(); j++) {
                OrderItem item = items[j];
                sb.append(o.getOrderId()).append("|")
                  .append(item.getOriginalFoodName()).append("|")
                  .append(item.getQuantity()).append("|")
                  .append(item.getSubtotal()).append("|")
                  .append(o.getStatus()).append("\n");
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
        int[][] pairCount = new int[fCount][fCount];
        double[][] pairRev = new double[fCount][fCount];
        int pendingOrConfirmed = 0;

        for (int o = 0; o < orderManager.getCount(); o++) {
            Order order = orderManager.getOrder(o);
            if ("Cancelled".equalsIgnoreCase(order.getStatus())) continue;
            if ("Pending".equalsIgnoreCase(order.getStatus()) || "Confirmed".equalsIgnoreCase(order.getStatus())) {
                pendingOrConfirmed++;
            }

            OrderItem[] items = order.getItems();
            int itemCnt = order.getItemCount();

            for (int a = 0; a < itemCnt; a++) {
                int idx1 = findFoodIndex(foodManager, items[a].getFood().getFoodId());
                if (idx1 == -1) continue;
                for (int b = a + 1; b < itemCnt; b++) {
                    int idx2 = findFoodIndex(foodManager, items[b].getFood().getFoodId());
                    if (idx2 == -1 || idx1 == idx2) continue;

                    int m1 = Math.min(idx1, idx2);
                    int m2 = Math.max(idx1, idx2);
                    pairCount[m1][m2]++;
                    pairRev[m1][m2] += (items[a].getSubtotal() + items[b].getSubtotal());
                }
            }
        }

        int bestI = 0, bestJ = 1, maxPair = 0;
        for (int i = 0; i < fCount; i++) {
            for (int j = i + 1; j < fCount; j++) {
                if (pairCount[i][j] > maxPair) {
                    maxPair = pairCount[i][j];
                    bestI = i;
                    bestJ = j;
                }
            }
        }

        String name1 = foodManager.getFood(bestI).getName();
        String name2 = foodManager.getFood(bestJ).getName();

        return String.format(
            "Top Paired Items: %s & %s (%d order(s), RM %.2f)\n" +
            "Bundle Analysis:\n" +
            "%s and %s were ordered together in %d valid order(s).\n" +
            "This combination generated RM %.2f in sales, with %d order(s) currently Pending or Confirmed.\n" +
            "Promotion Recommendation:\n" +
            "Create a combo meal pairing %s with %s at a 10%% bundle discount to boost multi-item checkouts.\n" +
            "Bundle top-selling main dishes with slower-moving snacks to encourage customers to try more items.",
            name1, name2, maxPair, pairRev[bestI][bestJ],
            name1, name2, maxPair,
            pairRev[bestI][bestJ], pendingOrConfirmed,
            name1, name2
        );
    }

    private int findFoodIndex(FoodManager fm, String foodId) {
        for (int i = 0; i < fm.getCount(); i++) {
            if (fm.getFood(i).getFoodId().equals(foodId)) return i;
        }
        return -1;
    }
}