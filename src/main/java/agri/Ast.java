package agri;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
/** Abstract syntax tree of the irrigation policy language, plus its evaluator. All nodes are immutable. */
public final class Ast {
    private Ast() {}
    public enum Field { MOISTURE, TEMPERATURE }
    public enum Op { LT, LE, GT, GE }
    public sealed interface Expr permits Compare, And, Or, Not {}
    public record Compare(Field field, Op op, double value) implements Expr {}
    public record And(Expr left, Expr right) implements Expr {}
    public record Or(Expr left, Expr right) implements Expr {}
    public record Not(Expr inner) implements Expr {}
    public sealed interface Action permits Irrigate, Stop, Alert {}
    /**
     * Precondition: {@code litres > 0}.
     * @param litres water to deliver
     */
    public record Irrigate(int litres) implements Action {
        /**
         * Precondition: litres positive. Postcondition: valid action.
     * @throws IllegalArgumentException if {@code litres <= 0}
         */
        public Irrigate { if (litres <= 0) throw new IllegalArgumentException("litres must be positive"); }
    }
    public record Stop() implements Action {}
    public record Alert(String message) implements Action {}
    public record Rule(String name, int priority, Expr when, Action then) {}

    /**
     * Precondition: arguments non-null. Postcondition: no side effects.
     * @param e condition
     * @param r reading
     * @return whether e holds for r
     */
    public static boolean holds(Expr e, TelemetryRecord r) {
        if (e instanceof And a) return holds(a.left(), r) && holds(a.right(), r);
        if (e instanceof Or o) return holds(o.left(), r) || holds(o.right(), r);
        if (e instanceof Not n) return !holds(n.inner(), r);
        Compare c = (Compare) e;
        double x = c.field() == Field.MOISTURE ? r.moisture() : r.temperature();
        return switch (c.op()) {
            case LT -> x < c.value();
            case LE -> x <= c.value();
            case GT -> x > c.value();
            case GE -> x >= c.value();
        };
    }

    /**
     * Precondition: rules and r non-null. Postcondition: no side effects.
     * @param rules candidate rules
     * @param r reading
     * @return the highest-priority rule that holds (ties: earliest), or empty
     */
    public static Optional<Rule> decide(List<Rule> rules, TelemetryRecord r) {
        return rules.stream().sorted(Comparator.comparingInt(Rule::priority).reversed())
                .filter(x -> holds(x.when(), r)).findFirst();
    }
}
