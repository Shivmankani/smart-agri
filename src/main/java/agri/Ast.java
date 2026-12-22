package agri;

import java.util.List;
import java.util.Objects;

/**
 * AST definitions for rules, boolean expressions, and irrigation actions.
 */
public final class Ast {
    private Ast() {}

    public sealed interface Expr permits Compare, And, Or, Not {
        boolean eval(TelemetryRecord r);
    }

    public record Compare(String field, String op, double value) implements Expr {
        public Compare {
            if (!"moisture".equals(field) && !"temperature".equals(field)) {
                throw new IllegalArgumentException("Unknown field: " + field);
            }
            if (!List.of("<", "<=", ">", ">=").contains(op)) {
                throw new IllegalArgumentException("Unknown operator: " + op);
            }
            if (Double.isNaN(value)) {
                throw new IllegalArgumentException("Threshold cannot be NaN");
            }
        }

        @Override
        public boolean eval(TelemetryRecord r) {
            double actual = "moisture".equals(field) ? r.moisture() : r.temperature();
            return switch (op) {
                case "<" -> actual < value;
                case "<=" -> actual <= value;
                case ">" -> actual > value;
                case ">=" -> actual >= value;
                default -> false;
            };
        }
    }

    public record And(Expr left, Expr right) implements Expr {
        public And {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public boolean eval(TelemetryRecord r) {
            return left.eval(r) && right.eval(r);
        }
    }

    public record Or(Expr left, Expr right) implements Expr {
        public Or {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public boolean eval(TelemetryRecord r) {
            return left.eval(r) || right.eval(r);
        }
    }

    public record Not(Expr inner) implements Expr {
        public Not {
            Objects.requireNonNull(inner, "inner");
        }

        @Override
        public boolean eval(TelemetryRecord r) {
            return !inner.eval(r);
        }
    }

    public sealed interface Action permits Irrigate, Stop, Alert {}

    public record Irrigate(double litres) implements Action {
        public Irrigate {
            if (Double.isNaN(litres) || litres <= 0) {
                throw new IllegalArgumentException("Irrigation litres must be > 0");
            }
        }
    }

    public record Stop() implements Action {}

    public record Alert(String message) implements Action {
        public Alert {
            Objects.requireNonNull(message, "message");
        }
    }

    public record Rule(String name, double priority, Expr condition, Action action) {
        public Rule {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Rule name must not be blank");
            }
            Objects.requireNonNull(condition, "condition");
            Objects.requireNonNull(action, "action");
        }
    }
}
