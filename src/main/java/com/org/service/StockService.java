package com.org.service;

public class StockService extends AbstractService {

    private int qtyOnHand;

    public StockService(int qtyOnHand) {
        validateNonNegative(qtyOnHand, "Initial quantity");
        this.qtyOnHand = qtyOnHand;
    }

    /**
     * Adds stock and returns the new quantity on hand.
     *
     * @throws ArithmeticException if the total would overflow an int (the stock is left unchanged);
     *         plain {@code +} would wrap around to a negative quantity on hand
     */
    public int add(int qty) {
        validateNonNegative(qty, "Quantity");
        qtyOnHand = Math.addExact(qtyOnHand, qty);
        return qtyOnHand;
    }

    public int deduct(int qty) {
        validateNonNegative(qty, "Quantity");
        int newQty = qtyOnHand - qty;
        if (newQty < 0) {
            throw new IllegalArgumentException(
                "Insufficient stock. Available: " + qtyOnHand + ", Requested: " + qty);
        }
        qtyOnHand = newQty;
        return qtyOnHand;
    }

    public int getQuantityOnHand() {
        return qtyOnHand;
    }

    public boolean isEmpty() {
        return qtyOnHand == 0;
    }

    // Boundary: >= means exactly-equal quantity is sufficient
    public boolean hasEnough(int qty) {
        validateNonNegative(qty, "Quantity");
        return qtyOnHand >= qty;
    }
}
