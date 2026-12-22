package agri;
import java.util.ArrayList;
import java.util.List;
/**
 * Mutable, thread-safe ADT for one field zone.
 * AF(id, irrigating, litres, history) = zone `id`, whose valve is open iff irrigating, which has
 *   received `litres` of water and whose latest readings, oldest first, are `history`.
 * RI: id non-blank; {@code litres >= 0}; {@code history.size() <= MAX}; every reading in history has zoneId == id.
 * Rep exposure: fields are private; history() returns an immutable copy of immutable records.
 * Thread safety: monitor pattern; every access to the rep holds this object's lock.
 */
public final class ZoneState {
    static final int MAX = 100;
    private final String id;
    private final List<TelemetryRecord> history = new ArrayList<>();
    private boolean irrigating;
    private long litres;

    /**
     * Creates an empty zone.
     * Precondition: id non-blank. Postcondition: no readings, no water, valve closed.
     * @param id zone name
     * @throws IllegalArgumentException if id is blank
     * @throws NullPointerException if id is null
     */
    public ZoneState(String id) {
        if (id.isBlank()) throw new IllegalArgumentException("blank id");
        this.id = id;
        assert checkRep();
    }
    private boolean checkRep() {
        return !id.isBlank() && litres >= 0 && history.size() <= MAX
                && history.stream().allMatch(r -> r.zoneId().equals(id));
    }
    /**
     * Stores a reading, discarding the oldest beyond MAX.
     * Precondition: r non-null and r.zoneId() equals this id. Postcondition: r is the newest reading.
     * @param r the reading
     * @throws IllegalArgumentException if r belongs to another zone
     */
    public synchronized void observe(TelemetryRecord r) {
        assert checkRep();
        if (!r.zoneId().equals(id)) throw new IllegalArgumentException("wrong zone: " + r.zoneId());
        history.add(r);
        if (history.size() > MAX) history.remove(0);
        assert checkRep();
    }
    /**
     * Records an irrigation command.
     * Precondition: {@code amount > 0}. Postcondition: valve open, total increased by amount.
     * @param amount litres
     * @throws IllegalArgumentException if {@code amount <= 0}
     */
    public synchronized void irrigate(int amount) {
        assert checkRep();
        if (amount <= 0) throw new IllegalArgumentException("amount: " + amount);
        irrigating = true;
        litres += amount;
        assert checkRep();
    }
    /**
     * Closes the valve.
     * Precondition: none. Postcondition: valve closed; total and readings unchanged.
     */
    public synchronized void stop() { assert checkRep(); irrigating = false; assert checkRep(); }
    /**
     * Precondition: none. Postcondition: state unchanged.
     * @return whether the valve is open
     */
    public synchronized boolean irrigating() {
        assert checkRep();
        boolean result = irrigating;
        assert checkRep();
        return result;
    }
    /**
     * Precondition: none. Postcondition: state unchanged.
     * @return total litres delivered
     */
    public synchronized long litres() {
        assert checkRep();
        long result = litres;
        assert checkRep();
        return result;
    }
    /**
     * Precondition: none. Postcondition: state unchanged.
     * @return an immutable snapshot of the readings, oldest first
     */
    public synchronized List<TelemetryRecord> history() {
        assert checkRep();
        List<TelemetryRecord> result = List.copyOf(history);
        assert checkRep();
        return result;
    }
}
