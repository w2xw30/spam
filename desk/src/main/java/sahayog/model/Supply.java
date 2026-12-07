package sahayog.model;

import sahayog.exceptions.InsufficientStockException;

public class Supply {
    private final int id;
    private final String itemName;
    private final String unit;
    private int stock;
    private int lowThreshold;

    public Supply(int id, String itemName, String unit, int stock, int lowThreshold) {
        this.id = id;
        this.itemName = itemName;
        this.unit = unit;
        this.stock = stock;
        this.lowThreshold = lowThreshold;
    }

    /** Takes items out of stock. The database does the same check inside a transaction. */
    public void deduct(int quantity) throws InsufficientStockException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be more than 0");
        }
        if (quantity > stock) {
            throw new InsufficientStockException(itemName, quantity, stock);
        }
        stock -= quantity;
    }

    public void add(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be more than 0");
        }
        stock += quantity;
    }

    public boolean isLow() {
        return stock <= lowThreshold;
    }

    public int getId() { return id; }
    public String getItemName() { return itemName; }
    public String getUnit() { return unit; }
    public int getStock() { return stock; }
    public int getLowThreshold() { return lowThreshold; }

    @Override
    public String toString() {
        return itemName;
    }
}
