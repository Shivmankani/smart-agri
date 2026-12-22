package agri;
import java.util.concurrent.atomic.AtomicInteger;
/** Shared water budget. Invariant: {@code 0 <= used <= limit}. Thread-safe through compare-and-set. */
public final class WaterBudget {
    private final int limit;
    private final AtomicInteger used = new AtomicInteger();
    /**
     * Precondition: {@code limit >= 0}. Postcondition: nothing used yet.
     * @param limit maximum litres
     * @throws IllegalArgumentException if limit is negative
     */
    public WaterBudget(int limit) {
        if (limit < 0) throw new IllegalArgumentException("negative limit");
        this.limit = limit;
    }
    /**
     * Precondition: {@code amount > 0}.
     * Postcondition: returns true and adds amount to used if it fits; otherwise returns false, changing nothing.
     * @param amount litres wanted
     * @return whether the water was reserved
     * @throws IllegalArgumentException if {@code amount <= 0}
     */
    public boolean reserve(int amount) {
        if (amount <= 0) throw new IllegalArgumentException("amount: " + amount);
        while (true) {
            int now = used.get();
            if (amount > limit - now) return false;
            if (used.compareAndSet(now, now + amount)) return true;
        }
    }
    /**
     * Precondition: none. Postcondition: state unchanged.
     * @return litres reserved so far
     */
    public int used() { return used.get(); }
}
