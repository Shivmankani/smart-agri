package agri;
import java.nio.file.*;
import java.util.*;
/** Demo: load the policy, stream simulated readings for three zones, print the decisions. */
public final class Main {
    private Main() {}
    /**
     * Precondition: args non-null. Postcondition: decisions or policy errors are printed.
     * @param args optional policy file path
     * @throws Exception on I/O or worker failure
     */
    public static void main(String[] args) throws Exception {
        List<Ast.Rule> rules;
        try {
            rules = PolicyLoader.load(Files.readString(Path.of(args.length > 0 ? args[0] : "policy.irr")));
        } catch (IllegalArgumentException e) {
            System.out.println("Policy rejected: " + e.getMessage());
            return;
        }
        var zones = List.of("north", "south", "east");
        var net = new PipeNetwork(Map.of("pump", List.of("north"), "north", List.of("south"), "south", List.of("east")));
        var engine = new Engine(rules, zones, net, new WaterBudget(200));
        Map<String, List<TelemetryRecord>> streams = new HashMap<>();
        Random random = new Random(314);
        for (String z : zones) {
            List<TelemetryRecord> s = new ArrayList<>();
            for (int i = 0; i < 5; i++)
                s.add(new TelemetryRecord(z, random.nextInt(80), 20 + random.nextInt(25), List.of("sim")));
            streams.put(z, s);
        }
        engine.run(streams);
        engine.events().forEach(System.out::println);
    }
}
