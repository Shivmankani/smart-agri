package agri;
import java.util.*;
import org.antlr.v4.runtime.*;
/** Parses policy text into AST rules using the ANTLR-generated lexer and parser. */
public final class PolicyLoader {
    private PolicyLoader() {}
    /**
     * Precondition: source non-null. Postcondition: returns the rules in source order.
     * @param source policy text
     * @return immutable rule list
     * @throws IllegalArgumentException for syntax errors (all listed) or an invalid number
     */
    public static List<Ast.Rule> load(String source) {
        List<String> errors = new ArrayList<>();
        BaseErrorListener listener = new BaseErrorListener() {
            @Override public void syntaxError(Recognizer<?, ?> rec, Object sym, int line, int col,
                                              String msg, RecognitionException e) {
                errors.add("line " + line + ":" + col + " " + msg);
            }
        };
        PolicyLexer lexer = new PolicyLexer(CharStreams.fromString(source));
        lexer.removeErrorListeners();
        lexer.addErrorListener(listener);
        PolicyParser parser = new PolicyParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(listener);
        PolicyParser.PolicyContext tree = parser.policy();
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("; ", errors));
        ExprBuilder exprs = new ExprBuilder();
        ActionBuilder actions = new ActionBuilder();
        return tree.rule_().stream().map(r -> new Ast.Rule(r.ID().getText(),
                whole(r.NUMBER().getSymbol()), exprs.visit(r.expr()), actions.visit(r.action()))).toList();
    }
    private static int whole(Token t) {
        try {
            return Integer.parseInt(t.getText());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("line " + t.getLine() + ":" + t.getCharPositionInLine()
                    + " expected a whole number, got " + t.getText(), e);
        }
    }
    private static final class ExprBuilder extends PolicyBaseVisitor<Ast.Expr> {
        @Override public Ast.Expr visitNotExpr(PolicyParser.NotExprContext c) { return new Ast.Not(visit(c.expr())); }
        @Override public Ast.Expr visitAndExpr(PolicyParser.AndExprContext c) { return new Ast.And(visit(c.expr(0)), visit(c.expr(1))); }
        @Override public Ast.Expr visitOrExpr(PolicyParser.OrExprContext c) { return new Ast.Or(visit(c.expr(0)), visit(c.expr(1))); }
        @Override public Ast.Expr visitParenExpr(PolicyParser.ParenExprContext c) { return visit(c.expr()); }
        @Override public Ast.Expr visitCompare(PolicyParser.CompareContext c) {
            Ast.Op op = switch (c.op.getText()) {
                case "<" -> Ast.Op.LT; case "<=" -> Ast.Op.LE; case ">" -> Ast.Op.GT; default -> Ast.Op.GE; };
            return new Ast.Compare(Ast.Field.valueOf(c.field.getText().toUpperCase(Locale.ROOT)), op,
                    Double.parseDouble(c.NUMBER().getText()));
        }
    }
    private static final class ActionBuilder extends PolicyBaseVisitor<Ast.Action> {
        @Override public Ast.Action visitIrrigate(PolicyParser.IrrigateContext c) { return new Ast.Irrigate(whole(c.NUMBER().getSymbol())); }
        @Override public Ast.Action visitStop(PolicyParser.StopContext c) { return new Ast.Stop(); }
        @Override public Ast.Action visitAlert(PolicyParser.AlertContext c) {
            String s = c.STRING().getText();
            return new Ast.Alert(s.substring(1, s.length() - 1));
        }
    }
}
