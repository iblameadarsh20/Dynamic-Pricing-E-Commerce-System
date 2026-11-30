/**
 * Represents a single product being priced.
 * elasticity models how sharply demand falls as price rises above basePrice.
 */
public class Product {

    int productId;
    String name;
    double basePrice;
    int inventory;
    double elasticity;   // e.g. 0.5 => demand drops 0.5% for every 1% price increase
    double minPrice;
    double maxPrice;

    public Product(int productId, String name, double basePrice, int inventory,
                   double elasticity, double minPrice, double maxPrice) {
        this.productId = productId;
        this.name = name;
        this.basePrice = basePrice;
        this.inventory = inventory;
        this.elasticity = elasticity;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    @Override
    public String toString() {
        return "Product{" + "id=" + productId + ", name='" + name + '\'' +
                ", basePrice=" + basePrice + ", inventory=" + inventory + '}';
    }
}
