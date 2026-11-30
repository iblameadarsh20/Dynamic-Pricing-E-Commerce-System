import java.util.*;

/**
 * DYNAMIC PRICING ENGINE
 * =======================
 * Problem: Given a product with Q units of inventory and T selling periods
 * (e.g. days) remaining, choose a price for EACH period so that TOTAL
 * REVENUE across all periods is maximized, without exceeding inventory.
 *
 * Why Dynamic Programming:
 * The price chosen today affects how much inventory is left for future
 * periods, and future demand/prices depend on that leftover inventory.
 * This is a classic "decisions affect future state" problem -> optimal
 * substructure + overlapping subproblems -> DP.
 *
 * DP STATE:
 *   dp[t][q] = maximum achievable revenue from period t to T-1,
 *              given q units of inventory remaining at the start of period t.
 *
 * DP TRANSITION:
 *   dp[t][q] = max over valid price p of:
 *              revenue(p, t, q) + dp[t+1][q - demand(p, t, q)]
 *
 * BASE CASE:
 *   dp[T][q] = 0  (no periods left, no more revenue possible)
 *
 * ANSWER:
 *   dp[0][Q]  (max revenue from period 0 with full inventory Q)
 *
 * WHERE BINARY SEARCH FITS:
 * For a FIXED (t, q), revenue as a function of price p is a concave
 * (unimodal) curve: revenue = p * demand(p), and demand decreases
 * linearly as p increases. Instead of brute-force scanning every price
 * in the allowed range (O(P) per state -> O(T * Q * P) overall), we
 * binary-search over the sorted price grid for the peak of this unimodal
 * function: O(log P) per state -> O(T * Q * log P) overall.
 */
public class DynamicPricingEngine {

    private final Product product;
    private final int[] baseDemand;   // baseDemand[t] = expected demand at basePrice in period t
    private final int periods;        // T
    private final double[] priceGrid; // discretized candidate prices between minPrice and maxPrice

    // memo tables
    private double[][] dp;        // dp[t][q]
    private double[][] chosenPrice; // best price chosen at state (t,q), for reconstruction

    public DynamicPricingEngine(Product product, int[] baseDemand, int priceSteps) {
        this.product = product;
        this.baseDemand = baseDemand;
        this.periods = baseDemand.length;
        this.priceGrid = buildPriceGrid(product.minPrice, product.maxPrice, priceSteps);
    }

    private double[] buildPriceGrid(double min, double max, int steps) {
        double[] grid = new double[steps];
        double step = (max - min) / (steps - 1);
        for (int i = 0; i < steps; i++) {
            grid[i] = min + i * step;
        }
        return grid;
    }

    /**
     * Raw (continuous, unrounded) demand model: linearly decreasing in
     * price relative to basePrice, clipped to [0, remaining inventory].
     *
     * IMPORTANT: this stays continuous (a double) — it is NOT rounded here.
     * Rounding early would put small "steps" into the revenue curve and
     * break the smooth, unimodal shape the binary search below depends on.
     * Rounding only happens once, at the very end, when we report the
     * actual whole units sold for the chosen price.
     */
    private double continuousDemand(double price, int period, int remainingInventory) {
        double raw = baseDemand[period] *
                (1 - product.elasticity * (price - product.basePrice) / product.basePrice);
        return Math.max(0.0, Math.min(raw, remainingInventory));
    }

    private double continuousRevenueAt(double price, int period, int remainingInventory) {
        return price * continuousDemand(price, period, remainingInventory);
    }

    /** Whole units actually sold at a given price — rounded only for the final report. */
    private int demandAt(double price, int period, int remainingInventory) {
        int units = (int) Math.round(continuousDemand(price, period, remainingInventory));
        return Math.min(units, remainingInventory); // rounding can't push us over what's left
    }

    /**
     * Binary search over the price grid to find the revenue-maximizing
     * price for a fixed (period, remainingInventory) state.
     * Works because revenue(price) = price * demand(price) is unimodal
     * (rises then falls) when demand is a smooth, continuous function
     * of price — we compare mid vs mid+1 and move toward the higher side.
     */
    private int binarySearchBestPriceIndex(int period, int remainingInventory) {
        int lo = 0, hi = priceGrid.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            double revMid = continuousRevenueAt(priceGrid[mid], period, remainingInventory);
            double revNext = continuousRevenueAt(priceGrid[mid + 1], period, remainingInventory);
            if (revNext > revMid) {
                lo = mid + 1;      // peak is to the right
            } else {
                hi = mid;          // peak is at mid or to the left
            }
        }
        return lo;
    }

    /** Runs the DP and returns the maximum total revenue. */
    public double solve() {
        int Q = product.inventory;
        dp = new double[periods + 1][Q + 1];
        chosenPrice = new double[periods + 1][Q + 1];

        // base case dp[periods][*] = 0 already true by default array init

        for (int t = periods - 1; t >= 0; t--) {
            for (int q = 0; q <= Q; q++) {
                // Binary search finds the best price for THIS state in O(log P)
                int bestIdx = binarySearchBestPriceIndex(t, q);
                double bestPrice = priceGrid[bestIdx];
                int unitsSold = demandAt(bestPrice, t, q);
                double rev = bestPrice * unitsSold;

                double future = dp[t + 1][q - unitsSold];
                dp[t][q] = rev + future;
                chosenPrice[t][q] = bestPrice;
            }
        }
        return dp[0][Q];
    }

    /** Reconstructs the day-by-day pricing plan after solve() has run. */
    public List<PricingDecision> reconstructPlan() {
        List<PricingDecision> plan = new ArrayList<>();
        int q = product.inventory;
        for (int t = 0; t < periods; t++) {
            double price = chosenPrice[t][q];
            int units = demandAt(price, t, q);
            double revenue = price * units;
            plan.add(new PricingDecision(t, price, units, revenue, q - units));
            q = q - units;
        }
        return plan;
    }

    /** Simple record-style holder for one period's decision. */
    public static class PricingDecision {
        public final int period;
        public final double price;
        public final int unitsSold;
        public final double revenue;
        public final int inventoryLeft;

        public PricingDecision(int period, double price, int unitsSold, double revenue, int inventoryLeft) {
            this.period = period;
            this.price = price;
            this.unitsSold = unitsSold;
            this.revenue = revenue;
            this.inventoryLeft = inventoryLeft;
        }

        @Override
        public String toString() {
            return String.format("Period %2d | Price: %7.2f | Units Sold: %3d | Revenue: %8.2f | Inventory Left: %d",
                    period, price, unitsSold, revenue, inventoryLeft);
        }
    }
}
