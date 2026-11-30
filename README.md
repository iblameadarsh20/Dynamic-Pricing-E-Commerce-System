# Dynamic Pricing E-Commerce System

Java + MySQL engine that computes the revenue-maximizing price for a product
across a series of time periods (e.g. days), given limited inventory and a
demand forecast, using **Dynamic Programming** + **Binary Search**.

## Files
- `schema.sql` — creates `products`, `demand_forecast`, `pricing_log` tables
- `sample_data.sql` — one sample product + 10-day demand forecast to test with
- `Product.java` — product model
- `DynamicPricingEngine.java` — the DP + binary search core
- `DBConnection.java` — JDBC connection (edit your password before running)
- `Main.java` — console menu: add product, run engine, view saved plans

When using option 1, the program also asks for the number of demand forecast
periods and the expected base demand for each period. This automatically
creates the required `demand_forecast` rows for the new product.

## How to run
1. `mysql -u root -p < schema.sql`
2. `mysql -u root -p < sample_data.sql`
3. Set the database credentials in PowerShell:
  `$env:DB_USER = "root"`
  `$env:DB_PASSWORD = "your_mysql_password"`
4. Compile the application:
  `javac Main.java`
5. Run the application:
  `java Main`
  `DBConnection.java` automatically loads the Connector/J JAR from `lib`.
6. Choose option 2, enter product ID `1`, watch it print the optimal
   price for each of the 10 days and the total max revenue.

## The algorithm, in plain terms

**Problem:** You have `Q` units of a product and `T` days to sell them.
Demand falls as price rises. Pick a price for each day to maximize total
revenue without running out of — or being left with unsold — stock.

**DP state:** `dp[t][q]` = max revenue achievable from day `t` onward,
given `q` units still in stock.

**Transition:**
```
dp[t][q] = max over price p of:  revenue(p, t, q) + dp[t+1][q - unitsSold(p, t, q)]
```

**Base case:** `dp[T][q] = 0` — no days left, nothing more to earn.

**Answer:** `dp[0][Q]`.

**Where binary search comes in:** for a *fixed* day and inventory level,
revenue as a function of price is a single hump — it rises, peaks, then
falls (because demand drops linearly as price rises). Instead of testing
every price in the grid to find that peak (which is what brute force
does), binary search finds it in O(log P) by comparing a price against
its neighbor and moving toward whichever side is higher. That drops the
engine's complexity from `O(T × Q × P)` to `O(T × Q × log P)`.

**One subtlety worth knowing cold (likely to come up if they push):**
the binary search only works because the revenue curve is *smooth*.
The code deliberately keeps demand as an unrounded decimal all the way
through the search comparisons (`continuousDemand`), and only rounds to
a whole number of units at the very end, when reporting what was
actually sold. Rounding earlier would put little "steps" in the curve
and could make the binary search converge on the wrong price — this was
caught and fixed by testing the search against a brute-force scan across
the whole price grid.

## Likely interview follow-ups
- "Why DP and not just picking the best price each day independently?"
  → Because today's price affects how much inventory is left, which
  changes what's optimal tomorrow. Greedy per-day pricing can sell out
  early at a low price and miss higher-demand days later.
- "What's the time complexity?" → `O(T × Q × log P)` where T = periods,
  Q = inventory, P = price grid size.
- "Why is revenue unimodal in price?" → demand decreases linearly as
  price increases, so revenue = price × demand is a downward-opening
  parabola (quadratic) — one peak.
- "What would you change for a real system?" → real demand curves
  aren't perfectly linear; you'd fit the elasticity from historical
  sales data instead of hardcoding it, and refresh forecasts daily.
