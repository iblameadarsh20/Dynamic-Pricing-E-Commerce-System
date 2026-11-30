import java.sql.*;
import java.util.*;

public class Main {

    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        while (true) {
            System.out.println("\n===== Dynamic Pricing E-Commerce System =====");
            System.out.println("1. Add Product");
            System.out.println("2. Run Pricing Engine for a Product");
            System.out.println("3. View Pricing Log");
            System.out.println("4. Exit");
            System.out.print("Enter Choice: ");

            int choice = sc.nextInt();

            switch (choice) {
                case 1 -> addProduct();
                case 2 -> runPricingEngine();
                case 3 -> viewPricingLog();
                case 4 -> {
                    System.out.println("Exiting...");
                    return;
                }
                default -> System.out.println("Invalid Choice!");
            }
        }
    }

    static void addProduct() {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            System.out.print("Name: ");
            sc.nextLine();
            String name = sc.nextLine();

            System.out.print("Base Price: ");
            double basePrice = sc.nextDouble();

            System.out.print("Inventory: ");
            int inventory = sc.nextInt();

            System.out.print("Elasticity (0.0 - 1.0): ");
            double elasticity = sc.nextDouble();

            System.out.print("Min Price: ");
            double minPrice = sc.nextDouble();

            System.out.print("Max Price: ");
            double maxPrice = sc.nextDouble();

            System.out.print("Number of demand forecast periods: ");
            int periods = sc.nextInt();
            if (periods <= 0) {
                System.out.println("Number of periods must be greater than zero.");
                conn.rollback();
                return;
            }

            String sql = "INSERT INTO products (name, base_price, inventory, elasticity, min_price, max_price) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            int productId;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.setDouble(2, basePrice);
                ps.setInt(3, inventory);
                ps.setDouble(4, elasticity);
                ps.setDouble(5, minPrice);
                ps.setDouble(6, maxPrice);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Could not retrieve the new product ID.");
                    }
                    productId = keys.getInt(1);
                }
            }

            String forecastSql = "INSERT INTO demand_forecast (product_id, period, base_demand) VALUES (?, ?, ?)";
            try (PreparedStatement forecastPs = conn.prepareStatement(forecastSql)) {
                for (int period = 0; period < periods; period++) {
                    System.out.print("Base demand for period " + period + ": ");
                    int baseDemand = sc.nextInt();
                    if (baseDemand < 0) {
                        System.out.println("Base demand cannot be negative.");
                        conn.rollback();
                        return;
                    }
                    forecastPs.setInt(1, productId);
                    forecastPs.setInt(2, period);
                    forecastPs.setInt(3, baseDemand);
                    forecastPs.addBatch();
                }
                forecastPs.executeBatch();
            }

            conn.commit();

            System.out.println("Product and demand forecast added successfully! Product ID: " + productId);

        } catch (SQLException e) {
            System.out.println("DB Error: " + e.getMessage());
        }
    }

    static void runPricingEngine() {
        try (Connection conn = DBConnection.getConnection()) {

            System.out.print("Enter Product ID: ");
            int productId = sc.nextInt();

            // Fetch product
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE product_id = ?");
            ps.setInt(1, productId);
            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                System.out.println("Product not found.");
                return;
            }

            Product product = new Product(
                    rs.getInt("product_id"),
                    rs.getString("name"),
                    rs.getDouble("base_price"),
                    rs.getInt("inventory"),
                    rs.getDouble("elasticity"),
                    rs.getDouble("min_price"),
                    rs.getDouble("max_price")
            );

            // Fetch demand forecast for this product, ordered by period
            PreparedStatement dps = conn.prepareStatement(
                    "SELECT base_demand FROM demand_forecast WHERE product_id = ? ORDER BY period ASC");
            dps.setInt(1, productId);
            ResultSet drs = dps.executeQuery();

            List<Integer> demandList = new ArrayList<>();
            while (drs.next()) {
                demandList.add(drs.getInt("base_demand"));
            }

            if (demandList.isEmpty()) {
                System.out.println("No demand forecast found for this product. Add rows to demand_forecast first.");
                return;
            }

            int[] baseDemand = demandList.stream().mapToInt(Integer::intValue).toArray();

            DynamicPricingEngine engine = new DynamicPricingEngine(product, baseDemand, 50); // 50-point price grid
            double maxRevenue = engine.solve();
            List<DynamicPricingEngine.PricingDecision> plan = engine.reconstructPlan();

            System.out.println("\nOptimal Pricing Plan for " + product.name + ":");
            for (DynamicPricingEngine.PricingDecision d : plan) {
                System.out.println(d);
            }
            System.out.printf("Total Maximum Revenue: %.2f%n", maxRevenue);

            // Persist the plan
            String insertSql = "INSERT INTO pricing_log (product_id, period, chosen_price, units_sold, revenue, inventory_left) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement insertPs = conn.prepareStatement(insertSql);
            for (DynamicPricingEngine.PricingDecision d : plan) {
                insertPs.setInt(1, productId);
                insertPs.setInt(2, d.period);
                insertPs.setDouble(3, d.price);
                insertPs.setInt(4, d.unitsSold);
                insertPs.setDouble(5, d.revenue);
                insertPs.setInt(6, d.inventoryLeft);
                insertPs.executeUpdate();
            }
            System.out.println("Pricing plan saved to pricing_log.");

        } catch (SQLException e) {
            System.out.println("DB Error: " + e.getMessage());
        }
    }

    static void viewPricingLog() {
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM pricing_log ORDER BY product_id, period");
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                System.out.printf("Product %d | Period %d | Price %.2f | Units %d | Revenue %.2f | Inventory Left %d%n",
                        rs.getInt("product_id"), rs.getInt("period"), rs.getDouble("chosen_price"),
                        rs.getInt("units_sold"), rs.getDouble("revenue"), rs.getInt("inventory_left"));
            }

        } catch (SQLException e) {
            System.out.println("DB Error: " + e.getMessage());
        }
    }
}
