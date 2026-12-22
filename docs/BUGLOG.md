# Bug log
These two defects were **injected deliberately** into a copy of the code to practise localisation.
They are not bugs found in a supplied baseline. Output below is from real runs.

## 1. Route search ignores visited nodes
Change: `if (!seen.add(at)) return false;` -> `seen.add(at);`
```
Exception in thread "main" java.lang.StackOverflowError
	at agri.PipeNetwork.search(PipeNetwork.java:24)
	at agri.PipeNetwork.search(PipeNetwork.java:28)
	at agri.PipeNetwork.search(PipeNetwork.java:28)
```
Cause: the cycle pump->a->pump recurses forever, so the termination argument no longer holds. Fix: restore the guard.

## 2. History is never trimmed
Change: removed `history.remove(0)`.
```
Exception in thread "main" java.lang.AssertionError
	at agri.ZoneState.observe(ZoneState.java:35)
	at agri.CoreTest.main(CoreTest.java:30)
```
Cause: history.size() <= 100 (the RI) is broken; `assert checkRep()` stops at the faulty method. Fix: restore the trim.
