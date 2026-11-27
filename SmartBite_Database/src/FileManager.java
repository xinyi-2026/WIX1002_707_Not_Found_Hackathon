import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.IOException;

public class FileManager {

    // Check whether a String is empty or contains only spaces
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    // Check duplicate User ID
    private boolean isDuplicateUser(User[] users, int count, String id) {
        for (int i = 0; i < count; i++) {
            if (users[i].getUserID().equals(id)) {
                return true;
            }
        }
        return false;
    }

    // Check duplicate Food ID
    private boolean isDuplicateFood(Food[] foods, int count, String id) {
        for (int i = 0; i < count; i++) {
            if (foods[i].getFoodID().equals(id)) {
                return true;
            }
        }
        return false;
    }

    // Check duplicate Order ID
    private boolean isDuplicateOrder(Order[] orders, int count, String id) {
        for (int i = 0; i < count; i++) {
            if (orders[i].getOrderID().equals(id)) {
                return true;
            }
        }
        return false;
    }

    // Check duplicate Order Item ID
    private boolean isDuplicateOrderItem(
            OrderItem[] items, int count, String id) {

        for (int i = 0; i < count; i++) {
            if (items[i].getOrderItemID().equals(id)) {
                return true;
            }
        }
        return false;
    }

    // Save Users
    public void saveUsers(User[] users, int count) {

        try (PrintWriter pw = new PrintWriter(new FileWriter("users.txt"))) {

            for (int i = 0; i < count; i++) {

                User user = users[i];

                if (user == null) {
                    continue;
                }

                pw.println(
                        user.getUserID() + "," +
                        user.getName() + "," +
                        user.getEmail() + "," +
                        user.getPassword()
                );
            }

        } catch (IOException e) {
            System.out.println("Error saving users.");
        }
    }

    // Load Users
    public int loadUsers(User[] users) {

        int count = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("users.txt"))) {

            String line;

            while ((line = br.readLine()) != null && count < users.length) {

                String[] data = line.split(",", -1);

                if (data.length != 4) {
                    System.out.println("Invalid user format. Skipped.");
                    continue;
                }

                for (int i = 0; i < data.length; i++) {
                    data[i] = data[i].trim();
                }

                if (isBlank(data[0]) || isBlank(data[1])
                        || isBlank(data[2]) || isBlank(data[3])) {
                    System.out.println("Empty user information. Skipped.");
                    continue;
                }

                if (isDuplicateUser(users, count, data[0])) {
                    System.out.println("Duplicate User ID. Skipped.");
                    continue;
                }

                users[count] = new User(
                        data[0], data[1], data[2], data[3]
                );

                count++;
            }

        } catch (IOException e) {
            System.out.println("Error loading users.");
        }

        return count;
    }

    // Save Foods
    public void saveFoods(Food[] foods, int count) {

        try (PrintWriter pw = new PrintWriter(new FileWriter("foods.txt"))) {

            for (int i = 0; i < count; i++) {

                Food food = foods[i];

                if (food == null) {
                    continue;
                }

                pw.println(
                        food.getFoodID() + "," +
                        food.getFoodName() + "," +
                        food.getPrice() + "," +
                        food.getCategory() + "," +
                        food.isAvailable()
                );
            }

        } catch (IOException e) {
            System.out.println("Error saving foods.");
        }
    }

    // Load Foods
    public int loadFoods(Food[] foods) {

        int count = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("foods.txt"))) {

            String line;

            while ((line = br.readLine()) != null && count < foods.length) {

                String[] data = line.split(",", -1);

                if (data.length != 5) {
                    System.out.println("Invalid food format. Skipped.");
                    continue;
                }

                for (int i = 0; i < data.length; i++) {
                    data[i] = data[i].trim();
                }

                if (isBlank(data[0]) || isBlank(data[1])
                        || isBlank(data[3])) {
                    System.out.println("Empty food information. Skipped.");
                    continue;
                }

                if (isDuplicateFood(foods, count, data[0])) {
                    System.out.println("Duplicate Food ID. Skipped.");
                    continue;
                }

                try {

                    double price = Double.parseDouble(data[2]);

                    if (!Double.isFinite(price) || price < 0) {
                        System.out.println("Invalid food price. Skipped.");
                        continue;
                    }

                    if (!data[4].equalsIgnoreCase("true") && !data[4].equalsIgnoreCase("false")) {
                        System.out.println("Invalid food availability. Skipped.");
                        continue;
                    }

                    foods[count] = new Food(data[0], data[1], price, data[3], Boolean.parseBoolean(data[4]));

                    count++;

                } catch (NumberFormatException e) {
                    System.out.println("Invalid food price. Skipped.");
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading foods.");
        }

        return count;
    }

    // Save Orders
    public void saveOrders(Order[] orders, int count) {

        try (PrintWriter pw = new PrintWriter(new FileWriter("orders.txt"))) {

            for (int i = 0; i < count; i++) {

                Order order = orders[i];

                if (order == null) {
                    continue;
                }

                pw.println(
                        order.getOrderID() + "," +
                        order.getUserID() + "," +
                        order.getOrderDate() + "," +
                        order.getTotalAmount() + "," +
                        order.getStatus()
                );
            }

        } catch (IOException e) {
            System.out.println("Error saving orders.");
        }
    }

    // Load Orders
    public int loadOrders(Order[] orders) {

        int count = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("orders.txt"))) {

            String line;

            while ((line = br.readLine()) != null && count < orders.length) {

                String[] data = line.split(",", -1);

                if (data.length != 5) {
                    System.out.println("Invalid order format. Skipped.");
                    continue;
                }

                for (int i = 0; i < data.length; i++) {
                    data[i] = data[i].trim();
                }

                if (isBlank(data[0]) || isBlank(data[1]) || isBlank(data[2]) || isBlank(data[4])) {
                    System.out.println("Empty order information. Skipped.");
                    continue;
                }

                if (isDuplicateOrder(orders, count, data[0])) {
                    System.out.println("Duplicate Order ID. Skipped.");
                    continue;
                }

                try {
                    double amount = Double.parseDouble(data[3]);

                    if (!Double.isFinite(amount) || amount < 0) {
                        System.out.println("Invalid order amount. Skipped.");
                        continue;
                    }

                    orders[count] = new Order(data[0], data[1], data[2], amount, data[4]);

                    count++;

                } catch (NumberFormatException e) {
                    System.out.println("Invalid order amount. Skipped.");
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading orders.");
        }

        return count;
    }

    // Save Order Items
    public void saveOrderItems(OrderItem[] items, int count) {

        try (PrintWriter pw = new PrintWriter(new FileWriter("orderItems.txt"))) {

            for (int i = 0; i < count; i++) {

                OrderItem item = items[i];

                if (item == null) {
                    continue;
                }

                pw.println(
                        item.getOrderItemID() + "," +
                        item.getOrderID() + "," +
                        item.getFoodID() + "," +
                        item.getQuantity() + "," +
                        item.getUnitPrice() + "," +
                        item.getSubtotal()
                );
            }

        } catch (IOException e) {
            System.out.println("Error saving order items.");
        }
    }

    // Load Order Items
    public int loadOrderItems(OrderItem[] items) {

        int count = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("orderItems.txt"))) {

            String line;

            while ((line = br.readLine()) != null && count < items.length) {

                String[] data = line.split(",", -1);

                if (data.length != 6) {
                    System.out.println("Invalid order item format. Skipped.");
                    continue;
                }

                for (int i = 0; i < data.length; i++) {
                    data[i] = data[i].trim();
                }

                if (isBlank(data[0]) || isBlank(data[1])
                        || isBlank(data[2])) {
                    System.out.println("Empty order item information. Skipped.");
                    continue;
                }

                if (isDuplicateOrderItem(items, count, data[0])) {
                    System.out.println("Duplicate Order Item ID. Skipped.");
                    continue;
                }

                try {

                    int quantity = Integer.parseInt(data[3]);
                    double price = Double.parseDouble(data[4]);
                    double subtotal = Double.parseDouble(data[5]);

                    if (quantity <= 0 || !Double.isFinite(price)
                            || !Double.isFinite(subtotal)
                            || price < 0 || subtotal < 0) {
                        System.out.println("Invalid order item values. Skipped.");
                        continue;
                    }

                    items[count] = new OrderItem(
                            data[0],
                            data[1],
                            data[2],
                            quantity,
                            price,
                            subtotal
                    );

                    count++;

                } catch (NumberFormatException e) {
                    System.out.println("Invalid order item data. Skipped.");
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading order items.");
        }

        return count;
    }

    // Save Sales
    public void saveSales(SalesRecord[] records, int count) {

        try (PrintWriter pw = new PrintWriter(new FileWriter("sales.txt"))) {

            for (int i = 0; i < count; i++) {

                SalesRecord record = records[i];

                if (record == null) {
                    continue;
                }

                pw.println(
                        record.getFoodID() + "," +
                        record.getFoodName() + "," +
                        record.getQuantitySold() + "," +
                        record.getTotalRevenue()
                );
            }

        } catch (IOException e) {
            System.out.println("Error saving sales.");
        }
    }

    // Load Sales
    public int loadSales(SalesRecord[] records) {

        int count = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("sales.txt"))) {

            String line;

            while ((line = br.readLine()) != null && count < records.length) {

                String[] data = line.split(",", -1);

                if (data.length != 4) {
                    System.out.println("Invalid sales format. Skipped.");
                    continue;
                }

                for (int i = 0; i < data.length; i++) {
                    data[i] = data[i].trim();
                }

                if (isBlank(data[0]) || isBlank(data[1])) {
                    System.out.println("Empty sales information. Skipped.");
                    continue;
                }

                try {

                    int quantity = Integer.parseInt(data[2]);
                    double revenue = Double.parseDouble(data[3]);

                    if (quantity < 0 || !Double.isFinite(revenue)
                            || revenue < 0) {
                        System.out.println("Invalid sales values. Skipped.");
                        continue;
                    }

                    records[count] = new SalesRecord(
                            data[0],
                            data[1],
                            quantity,
                            revenue
                    );

                    count++;

                } catch (NumberFormatException e) {
                    System.out.println("Invalid sales data. Skipped.");
                }
            }

        } catch (IOException e) {
            System.out.println("Error loading sales.");
        }

        return count;
    }
}