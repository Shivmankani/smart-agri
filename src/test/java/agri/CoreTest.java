package agri;
import agri.Ast.*;
import java.util.*;
/** Dependency-free tests: equivalence partitions and boundary values. Run with -ea. */
public final class CoreTest {
    static int passed;
    static void check(boolean ok, String name) { if (!ok) throw new AssertionError(name); passed++; }
    static void rejects(Runnable r, String name) {
        try { r.run(); } catch (IllegalArgumentException | NullPointerException | UnsupportedOperationException e) { passed++; return; }
        throw new AssertionError(name);
    }
    static TelemetryRecord rec(String z, double m) { return new TelemetryRecord(z, m, 25, List.of()); }

    public static void main(String[] args) throws Exception {
        boolean ea = false; assert ea = true;
        check(ea, "run with -ea");
        // moisture partitions: below, [0,100], above, NaN
        rec("a", 0); rec("a", 100); passed += 2;
        for (double bad : new double[] {-0.1, 100.1, Double.NaN}) rejects(() -> rec("a", bad), "moisture " + bad);
        // immutability and rep exposure
        List<String> tags = new ArrayList<>(List.of("x"));
        var t = new TelemetryRecord("a", 1, 1, tags);
        tags.add("y");
        check(t.tags().size() == 1, "defensive copy");
        rejects(() -> t.tags().add("z"), "tags getter");
        var zone = new ZoneState("a");
        zone.observe(t);
        rejects(() -> zone.history().clear(), "history getter");
        rejects(() -> zone.observe(rec("b", 1)), "wrong zone");
        for (int i = 0; i < 101; i++) zone.observe(rec("a", 1));
        check(zone.history().size() == 100, "history cap");
        // budget boundaries
        var b = new WaterBudget(10);
        check(b.reserve(10), "exact fit");
        check(!b.reserve(1), "over limit");
        rejects(() -> b.reserve(0), "zero");
        // routing: cycle, reachable, unreachable
        var net = new PipeNetwork(Map.of("pump", List.of("a"), "a", List.of("pump", "b")));
        check(net.route("pump", "b").equals(List.of("pump", "a", "b")), "route");
        check(net.route("pump", "zz").isEmpty(), "unreachable");
        // rules: boundary and priority
        var dry = new Rule("dry", 1, new Compare(Field.MOISTURE, Op.LT, 30), new Irrigate(10));
        var alarm = new Rule("alarm", 2, new Compare(Field.MOISTURE, Op.LT, 10), new Alert("very dry"));
        check(Ast.decide(List.of(dry), rec("a", 30)).isEmpty(), "boundary 30");
        check(Ast.decide(List.of(dry, alarm), rec("a", 5)).orElseThrow() == alarm, "priority");
        // concurrency: 8 zones compete for 500 L
        Map<String, List<String>> links = new HashMap<>();
        Map<String, List<TelemetryRecord>> streams = new HashMap<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            String id = "z" + i;
            ids.add(id);
            streams.put(id, Collections.nCopies(1000, rec(id, 5)));
        }
        links.put("pump", ids);
        for (int run = 0; run < 20; run++) {
            var budget = new WaterBudget(500);
            var engine = new Engine(List.of(dry), ids, new PipeNetwork(links), budget);
            engine.run(streams);
            long total = ids.stream().mapToLong(i -> engine.zone(i).litres()).sum();
            check(budget.used() == 500 && total == 500, "budget race");
            check(engine.events().size() == 8000, "lost event");
        }
        System.out.println("All " + passed + " checks passed");
    }
}
