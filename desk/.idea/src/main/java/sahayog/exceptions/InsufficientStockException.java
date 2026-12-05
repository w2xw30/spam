package sahayog.exceptions;

/** Thrown when we try to send more of a supply than we have. */
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String item, int wanted, int available) {
        super("Not enough " + item + ": wanted " + wanted + ", only " + available + " in stock.");
    }
}
