
package model.order;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

import model.food.Food;
import model.food.FoodManager;
import model.exceptions.InvalidFoodException;
import model.exceptions.InvalidOrderException;
import model.storage.SupabaseStorage;

public class OrderFileManager {

    private String orderFileName;
    private String itemFileName;

    public OrderFileManager(String orderFileName,
                        String itemFileName) {

        if (orderFileName == null || orderFileName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order filename cannot be empty!"
            );
        }

        if (itemFileName == null || itemFileName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Order item filename cannot be empty!"
            );
        }

        this.orderFileName = orderFileName.trim();
        this.itemFileName = itemFileName.trim();
    }

    // Save orders and their items
    public void saveOrders(OrderManager manager)
            throws IOException {
        
        if (manager == null) {
            throw new IllegalArgumentException(
                    "Order manager cannot be null!"
            );
        }

        try (FileWriter orderWriter = new FileWriter(orderFileName);
            FileWriter itemWriter = new FileWriter(itemFileName)) {

        for (int i = 0; i < manager.getCount(); i++) {

            Order order = manager.getOrder(i);

            // Save main order information
            orderWriter.write(
                    order.getOrderId() + "|" +
                    order.getUserId() + "|" +
                    order.getPickupSlotId() + "|" +
                    order.getTotalAmount() + "|" +
                    order.getStatus() + "|" +
                    order.getRedeemedPoints() + "|" +
                    order.getEarnedPoints()+ "|" +
                    order.getCreatedAt()
            );

            orderWriter.write(System.lineSeparator());

            // Save order items
            OrderItem[] orderItems = order.getItems();

                for (int j = 0; j < order.getItemCount(); j++) {

                itemWriter.write(
                        order.getOrderId() + "|" +
                        orderItems[j].getFood().getFoodId() + "|" +
                        orderItems[j].getOriginalFoodName() + "|" +
                        orderItems[j].getOriginalFoodPrice() + "|" +
                        orderItems[j].getQuantity() + "|" +
                        orderItems[j].getCustomization() + "|" +
                        orderItems[j].getAddOnPrice()
                );

                itemWriter.write(System.lineSeparator());
            }
        }

        }
        
        SupabaseStorage.uploadFile(orderFileName);
        SupabaseStorage.uploadFile(itemFileName);

        System.out.println("Orders saved successfully!");
    }

    // Load orders and their items
    public void loadOrders(OrderManager manager,
                           FoodManager foodManager)
            throws IOException {

        File orderFile = new File(orderFileName);
        File itemFile = new File(itemFileName);

        if (!orderFile.exists() || !itemFile.exists()) {
            System.out.println(
                    "Order files not found. Starting empty."
            );
            return;
        }

        try (Scanner orderScanner = new Scanner(orderFile)) {

        while (orderScanner.hasNextLine()) {

            String line = orderScanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 5
                && data.length != 7
                && data.length != 8) {
                System.out.println("Invalid order record skipped.");
                continue;
            }

            try {

                String orderId = data[0];
                String userId = data[1];
                String pickupSlotId = data[2];
                double totalAmount = Double.parseDouble(data[3]);
                String status = data[4];

                // Count items belonging to this order
                int itemCount = 0;

                try (Scanner countScanner = new Scanner(itemFile)) {

                while (countScanner.hasNextLine()) {

                    String itemLine = countScanner.nextLine();
                    String[] itemData = itemLine.split("\\|", -1);

                    if ((itemData.length == 5 || itemData.length == 7) &&
                            itemData[0].equals(orderId)) {

                        itemCount++;
                    }
                }
            }

                if (itemCount == 0) {
                    System.out.println(
                            "Order without items skipped: " + orderId
                    );
                    continue;
                }

                OrderItem[] items = new OrderItem[itemCount];

                int index = 0;

                try (Scanner itemScanner = new Scanner(itemFile)) {

                while (itemScanner.hasNextLine()) {

                    String itemLine = itemScanner.nextLine();
                    String[] itemData = itemLine.split("\\|", -1);

                    if ((itemData.length == 5 || itemData.length == 7)
                            && itemData[0].equals(orderId)) {

                        Food food = foodManager.searchFoodById(
                                itemData[1]
                        );

                        if (food == null) {
                            throw new InvalidFoodException(
                                    "Food not found for order " + orderId
                            );
                        }

                        String originalFoodName;
                        double originalFoodPrice;
                        int quantity;
                        String customization;
                        double addOnPrice;

                        if (itemData.length == 7) {

                            originalFoodName = itemData[2];

                            originalFoodPrice =
                                    Double.parseDouble(itemData[3]);

                            quantity =
                                    Integer.parseInt(itemData[4]);

                            customization = itemData[5];

                            addOnPrice =
                                    Double.parseDouble(itemData[6]);

                        } else {

                            // Support old five-field records
                            originalFoodName = food.getName();
                            originalFoodPrice = food.getPrice();

                            quantity =
                                    Integer.parseInt(itemData[2]);

                            customization = itemData[3];

                            addOnPrice =
                                    Double.parseDouble(itemData[4]);
                        }

                        Food originalFood = new Food(
                                food.getFoodId(),
                                originalFoodName,
                                food.getDescription(),
                                food.getCategory(),
                                originalFoodPrice,
                                food.isAvailable()
                        );

                        items[index] = new OrderItem(
                                originalFood,
                                quantity,
                                customization,
                                addOnPrice
                        );

                        index++;
                    }
                }
            }

                Order order = new Order(
                        orderId,
                        userId,
                        items,
                        itemCount,
                        pickupSlotId,
                        totalAmount
                );

                order.setStatus(status);

                // Read reward information from newer order records.
                // Older five-field records default to zero.
                if (data.length >= 7) {

                    order.setRedeemedPoints(
                            Integer.parseInt(data[5]));

                    order.setEarnedPoints(
                            Integer.parseInt(data[6]));
                }
                
                // Read order creation time from new records.
                // Older records do not contain a reliable creation timestamp.
                if (data.length == 8) {
                    order.setCreatedAt(data[7]);
                } else {
                    order.setCreatedAt("");
                }

                manager.addLoadedOrder(order);

            } catch (InvalidFoodException |
                InvalidOrderException |
                IllegalArgumentException e) {

                System.out.println(
                        "Order record skipped: " + e.getMessage()
                );
            }
        }

        orderScanner.close();
        }
        System.out.println("Orders loaded successfully!");
    }
}
