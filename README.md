

```markdown
# Agentic Irrigation System (Smart Agriculture)

**SE-314 Software Construction — Semester Project**  
**Team Members:** Shiv Kumar (520777)

A rule-based irrigation agent for Smart Agriculture. It reads per-zone soil moisture and temperature telemetry, evaluates user-written policies compiled via ANTLR into an AST, and opens or closes valves within a shared water budget and strictly along existing pipe routes. It does not use a language model.

---

## Architecture

```text
policy.irr -> PolicyLoader (ANTLR) -> AST rules -> Engine (one worker task per zone) -> ZoneState, WaterBudget, PipeNetwork -> event log

```

### Core Components

| Class | Responsibility & Relations |
| --- | --- |
| `TelemetryRecord` | Immutable sensor reading (`zoneId`, `moisture`, `temperature`, `tags`); held by `ZoneState`. |
| `Ast` (`Rule`, `Expr`, `Action`) | Command and expression hierarchy (`Compare`, `And`, `Or`, `Not`, `Irrigate`, `Stop`, `Alert`); evaluated by `Engine`. |
| `ZoneState` | Mutable ADT, one per zone, owned by `Engine`. |
| `WaterBudget` | Thread-safe shared resource used by all worker tasks. |
| `PipeNetwork` | Immutable graph with recursive routing (`search`). |
| `Engine` | Composes the components above and runs per-zone workers on a fixed thread pool. |
| `PolicyLoader` | ANTLR visitor converting the parse tree into AST rules with error collection/recovery. |

---

## Policy Language Grammar (`Policy.g4`)

Policies are defined using a custom DSL parsed by ANTLR:

```antlr
grammar Policy;
policy : rule_+ EOF ;
rule_  : 'rule' ID 'priority' NUMBER ':' 'when' expr 'then' action ';' ;
expr   : 'not' expr                                                      # notExpr
       | expr 'and' expr                                                 # andExpr
       | expr 'or' expr                                                  # orExpr
       | '(' expr ')'                                                    # parenExpr
       | field=('moisture'|'temperature') op=('<'|'<='|'>'|'>=') NUMBER  # compare
       ;
action : 'irrigate' NUMBER      # irrigate
       | 'stop'                 # stop
       | 'alert' STRING         # alert
       ;
ID      : [a-zA-Z_] [a-zA-Z0-9_]* ;
NUMBER  : [0-9]+ ('.' [0-9]+)? ;
STRING  : '"' ~["\r\n]* '"' ;
COMMENT : '#' ~[\r\n]* -> skip ;
WS      : [ \t\r\n]+ -> skip ;

```

All syntax errors are collected and reported so invalid policies are rejected cleanly without crashing.

---

## Course Concept Mapping

* **Contracts:** Javadoc preconditions and postconditions; invalid input is rejected early.
* **Test-First & Partitions:** `CoreTest` covers moisture below, inside, above range, and `NaN`; boundaries `0`, `100`, `30`; budget exact fit and overflow.
* **Immutability:** Java records and `List.copyOf` prevent aliasing.
* **Recursion:** `PipeNetwork.search` uses a `visited` set to guarantee termination even on cyclic graphs.
* **ADT, AF, RI & `checkRep`:** Implemented in `ZoneState` and asserted on public methods.
* **Rep Exposure:** Private fields, immutable snapshots, verified by attempted mutation tests.
* **Grammar & AST:** `Policy.g4` and `PolicyLoader` visitor transform code into data (AST) interpreted by `Engine`.
* **Error Recovery:** Syntax errors are collected and reported; `Main` rejects invalid policies gracefully.
* **Concurrency & Thread Safety:** Fixed thread pool with one worker task per zone, synchronized `ZoneState`, compare-and-set (CAS) `WaterBudget`, and a concurrent event log queue. No thread holds two locks, preventing deadlock.

---

## ADT Specification: `ZoneState`

* **Abstraction Function (AF):** `AF(id, irrigating, litres, history)` is the zone named `id`, whose valve is open iff `irrigating` is true, which has received `litres` of water, and whose latest readings (oldest first) are `history`.
* **Representation Invariant (RI):** `id` is not blank; `litres >= 0`; `history` holds at most `100` readings; every reading belongs to this zone.

---

## Testing & Verification

* **`CoreTest`:** 58 checks passed (partitions, boundaries, rep-exposure mutation tests). Does not cover the ANTLR parser.
* **Concurrency Stress Test:** 20 runs × 8 zones × 8,000 readings per run verifying total water usage never exceeds the budget and event counts remain consistent.
* **Bug Localisation Log (`docs/BUGLOG.md`):** Documents two deliberately injected defects and how assertions/tests caught them:
1. `PipeNetwork.search` ignoring visited nodes → caught via `StackOverflowError` on cycle `pump->a->pump`.
2. `ZoneState.observe` skipping history trimming → caught via `AssertionError` from `checkRep()` (`history.size() <= 100`).



---

## How to Run

### 1. Core Tests (JDK 17+ only)

```bash
sh build.sh

```

### 2. ANTLR Parser & Demo (Maven + Internet required)

```bash
mvn compile exec:java

```

---

## Limitations

* Sensor telemetry is simulated.
* A valve stays open until a `stop` rule applies or a water budget request is refused.
* Water usage is accounted per irrigation command.
