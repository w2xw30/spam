package sahayog.model;

import org.junit.jupiter.api.Test;
import sahayog.exceptions.InsufficientStockException;

import static org.junit.jupiter.api.Assertions.*;

class SupplyTest {

    @Test
    void deductReducesStock() throws InsufficientStockException {
        Supply rice = new Supply(1, "Rice", "kg", 100, 20);
        rice.deduct(30);
        assertEquals(70, rice.getStock());
    }

    @Test
    void cannotTakeMoreThanStock() {
        Supply tarp = new Supply(2, "Tarpaulin", "piece", 5, 2);
        InsufficientStockException e = assertThrows(InsufficientStockException.class, () -> tarp.deduct(6));
        assertTrue(e.getMessage().contains("Tarpaulin"));
        assertEquals(5, tarp.getStock());   // unchanged
    }

    @Test
    void zeroOrNegativeIsRejected() {
        Supply s = new Supply(3, "Blanket", "piece", 10, 2);
        assertThrows(IllegalArgumentException.class, () -> s.deduct(0));
        assertThrows(IllegalArgumentException.class, () -> s.add(-1));
    }

    @Test
    void lowStockWhenAtOrBelowThreshold() throws InsufficientStockException {
        Supply s = new Supply(4, "Stretcher", "piece", 4, 3);
        assertFalse(s.isLow());
        s.deduct(1);
        assertTrue(s.isLow());
    }
}
