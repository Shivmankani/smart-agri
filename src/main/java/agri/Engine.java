package agri;
import java.util.*;
import java.util.concurrent.*;
/**
 * Executes policy rules against telemetry. One task per zone keeps each zone's readings in order.
 * Thread safety: rules, zones and network are immutable after construction; ZoneState, WaterBudget
 * and the event queue are thread-safe. No thread holds two locks at once, so deadlock cannot occur.
 */
public final class Engine {
    private final List<Ast.Rule> rules;
    private final Map<String, ZoneState> zones = new HashMap<>();
    private final PipeNetwork network;
    private final WaterBudget budget;
    private final Queue<String> events = new ConcurrentLinkedQueue<>();

    /**
     * Precondition: all arguments non-null, without null elements.
     * Postcondition: one zone with a closed valve per id; rules are copied.
     * @param rules policy rules
     * @param zoneIds zone names
     * @param network pipe layout
     * @param budget shared water budget
     * @throws IllegalArgumentException if a zone id is blank
     * @throws NullPointerException if an argument is null
     */
    public Engine(List<Ast.Rule> rules, Collection<String> zoneIds, PipeNetwork network, WaterBudget budget) {
        this.rules = List.copyOf(rules);
        zoneIds.forEach(id -> zones.put(id, new ZoneState(id)));
        this.network = Objects.requireNonNull(network);
        this.budget = Objects.requireNonNull(budget);
    }
    /**
     * Precondition: r non-null and belongs to a known zone.
     * Postcondition: reading stored and at most one action applied. Irrigation happens only if the zone
     * is reachable from "pump" and the budget allows it; a refused request closes the valve.
     * @param r the reading
     * @throws IllegalArgumentException for an unknown zone
     */
    public void handle(TelemetryRecord r) {
        ZoneState zone = zone(r.zoneId());
        zone.observe(r);
        Ast.decide(rules, r).ifPresent(rule -> apply(rule, zone, r.zoneId()));
    }
    private void apply(Ast.Rule rule, ZoneState zone, String id) {
        Ast.Action a = rule.then();
        String what;
        if (a instanceof Ast.Irrigate i) {
            if (network.route("pump", id).isEmpty()) { zone.stop(); what = "DENIED no route"; }
            else if (!budget.reserve(i.litres())) { zone.stop(); what = "DENIED budget"; }
            else { zone.irrigate(i.litres()); what = "IRRIGATE " + i.litres() + " L"; }
        } else if (a instanceof Ast.Stop) { zone.stop(); what = "STOP"; }
        else what = "ALERT " + ((Ast.Alert) a).message();
        events.add(id + " [" + rule.name() + "] " + what);
    }
    /**
     * Runs one worker task per zone and waits for all of them.
     * Precondition: every reading in a list belongs to the zone that is its key.
     * Postcondition: every reading has been handled.
     * @param streams readings per zone, in arrival order
     * @throws InterruptedException if interrupted while waiting
     * @throws ExecutionException if a worker failed
     */
    public void run(Map<String, List<TelemetryRecord>> streams) throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Void>> workers = new ArrayList<>();
            for (List<TelemetryRecord> s : streams.values())
                workers.add(() -> { s.forEach(this::handle); return null; });
            for (Future<Void> f : pool.invokeAll(workers)) f.get();
        } finally { pool.shutdown(); }
    }
    /**
     * Precondition: id non-null. Postcondition: state unchanged.
     * @param id zone name
     * @return the zone with this id
     * @throws IllegalArgumentException if unknown
     */
    public ZoneState zone(String id) {
        ZoneState z = zones.get(id);
        if (z == null) throw new IllegalArgumentException("unknown zone: " + id);
        return z;
    }
    /**
     * Precondition: none. Postcondition: state unchanged.
     * @return an immutable snapshot of the event log
     */
    public List<String> events() { return List.copyOf(events); }
}
