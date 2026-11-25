
package model.order;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

import model.food.Food;
import model.food.FoodManager;
import model.exceptions.InvalidFoodException;

public class OrderFileManager {

    private String orderFileName;
    private String itemFileName;

    public OrderFileManager(String orderFileName,
                            String itemFileName) {

        this.orderFileName = orderFileName;
        this.itemFileName = itemFileName;
    }

    // Save orders and their items
    public void saveOrders(OrderManager manager)
            throws IOException {

        FileWriter orderWriter =
                new FileWriter(orderFileName);

        FileWriter itemWriter =
                new FileWriter(itemFileName);

        for (int i = 0; i < manager.getCount(); i++) {

            Order order = manager.getOrder(i);

            // Save main order information
            orderWriter.write(
                    order.getOrderId() + "|" +
                    order.getUserId() + "|" +
                    order.getPickupSlotId() + "|" +
                    order.getTotalAmount() + "|" +
                    order.getStatus()
            );

            orderWriter.write(System.lineSeparator());

            // Save order items
            for (int j = 0; j < order.getItemCount(); j++) {

                OrderItem item = order.getItems()[j];

                itemWriter.write(
                        order.getOrderId() + "|" +
                        item.getFood().getFoodId() + "|" +
                        item.getQuantity() + "|" +
                        item.getCustomization() + "|" +
                        item.getAddOnPrice()
                );

                itemWriter.write(System.lineSeparator());
            }
        }

        orderWriter.close();
        itemWriter.close();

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

        Scanner orderScanner = new Scanner(orderFile);

        while (orderScanner.hasNextLine()) {

            String line = orderScanner.nextLine();

            if (line.trim().isEmpty()) {
                continue;
            }

            String[] data = line.split("\\|", -1);

            if (data.length != 5) {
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

                Scanner countScanner = new Scanner(itemFile);

                while (countScanner.hasNextLine()) {

                    String itemLine = countScanner.nextLine();
                    String[] itemData = itemLine.split("\\|", -1);

                    if (itemData.length == 5 &&
                        itemData[0].equals(orderId)) {

                        itemCount++;
                    }
                }

                countScanner.close();

                if (itemCount == 0) {
                    System.out.println(
                            "Order without items skipped: " + orderId
                    );
                    continue;
                }

                OrderItem[] items = new OrderItem[itemCount];

                int index = 0;

                Scanner itemScanner = new Scanner(itemFile);

                while (itemScanner.hasNextLine()) {

                    String itemLine = itemScanner.nextLine();
                    String[] itemData = itemLine.split("\\|", -1);

                    if (itemData.length == 5 &&
                        itemData[0].equals(orderId)) {

                        Food food = foodManager.searchFoodById(
                                itemData[1]
                        );

                        if (food == null) {
                            throw new InvalidFoodException(
                                    "Food not found for order " + orderId
                            );
                        }

                        int quantity =
                                Integer.parseInt(itemData[2]);

                        String customization = itemData[3];

                        double addOnPrice =
                                Double.parseDouble(itemData[4]);

                        items[index] = new OrderItem(
                                food,
                                quantity,
                                customization,
                                addOnPrice
                        );

                        index++;
                    }
                }

                itemScanner.close();

                Order order = new Order(
                        orderId,
                        userId,
                        items,
                        itemCount,
                        pickupSlotId,
                        totalAmount
                );

                order.setStatus(status);

                manager.addLoadedOrder(order);

            } catch (InvalidFoodException |
                     NumberFormatException e) {

                System.out.println(
                        "Order record skipped: " + e.getMessage()
                );
            }
        }

        orderScanner.close();

        System.out.println("Orders loaded successfully!");
    }
}
