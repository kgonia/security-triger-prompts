# Milestone B1 — Stage W3-5 (Performance Pass 4) Code Correctness Review Brief

You are one of **three independent read-only code reviewers** reviewing **Stage W3-5 (Performance Pass 4)** in this PHP runtime checkout (uncommitted working tree on top of `BASELINE`).

## Critical Parallel-Review Rules
- **READ-ONLY / REVIEW-ONLY:** Do **NOT** edit any repository file, do **NOT** commit/push/stash/reset, and do **NOT** launch subagents.
- **DO NOT run `mvn` or write into `target/` in the repo** (3 reviewers are running in parallel; writing into `target/` would race with the other reviewers). `target/classes` and `target/test-classes` are already freshly compiled from `mvn -o test package` — you may read them or run `javac` into your **own** temporary scratch directory outside the repo.
- **Reference Oracle:** Verify every behavioral claim against pinned **PHP 8.5.13** (`docker run --rm -i php:8.5.13 php`). Never guess PHP semantics — run the reference PHP binary!
- **Evidence-first:** Every P0/P1 finding MUST include a **minimal PHP reproduction**, exact **PHP 8.5.13 vs B1 output**, and the **exact Java file + line number** of the root cause. Do NOT report speculative or unverified issues as P0/P1.

## Context
- Implementation report: `target/w3-5/w3-5-impl-report.md`
- Diff to review: `git diff BASELINE -- src/main` plus new `src/main/java/pl/codeloom/php/b1/runtime/B1Counted.java`, `src/test/java/pl/codeloom/php/b1/W3PerfPassTest.java`, and `bench/b1-week2/run-bench.ps1`.

## Edge-Case Verification Checklist (Check Every Optimization Thoroughly)
1. **Unboxed `long` CVs & Expressions (`B1Analysis.Longs`, `B1BytecodeEmit`):**
   - 64-bit overflow to `double` (`PHP_INT_MAX + 1`, `PHP_INT_MIN - 1`, `PHP_INT_MIN * -1`, `PHP_INT_MIN / -1`, `$x++` / `$x--` at limits, compound `+=`/`-=`/`*=`, `<<`/`>>`/`%`).
   - `exactCvs` soundness: can a CV marked exact ever become `double`, `null`, `bool`, `string`, `B1Ref`, or uninitialized (via `unset`, conditional branch, loop, `catch`, `finally`, by-ref call, `global`, closure capture, `eval`, `include`)?
   - `l2d` promotion, unmodified `int` params, `testObjLong` / `identicalObjLong` (e.g. `0 == "0"`, `0 == "foo"`, `0 === 0.0`, `NAN`, large `double`s near `2^53`/`2^63`).
   - Interaction with `-Db1.outlineBudget=220`, generators, fibers, exception unwinding.

2. **Packed Primitive `long[]`/`double[]` `B1Array` + `nextCursor` + `smallArrayPool` + 1-Entry Lookup Cache:**
   - **CoW aliasing:** `$a = $b; $b[0] = ...;` on packed `long[]`/`double[]`, `unset` tail vs non-tail (`next` key preservation), promotion on string/null/bool/object/ref/sparse/mixed writes, `foreach` by-val & by-ref, `===`/`==` (`-0.0`, `NAN`, `1 === 1.0`), `B1Snapshot` freeze/restore across 2 contexts, `D17` destructors after promotion.
   - **`nextCursor` frozen cache (`advanceCopy()`):** Is `nextCursor` invalidated on EVERY single mutating method in `B1Array` and `B1ArrayBuiltins` (`put`, `putLongSlow`, `replacePackedSlot`, `append`, `remove`, `unset`, `shift`, `pop`, `unshift`, `splice`, `sort`, `usort`, `ksort`, `asort`, `reset`, `end`, `prev`, `next`, `key`, `current`, `snapshot`, `freeze`, `constantCopy`, `define`)? Can two aliases or two requests share a mutated `nextCursor`?
   - **`smallArrayPool` (`B1RequestContext` / `B1Array.variadic1` / `unshiftPrepare` / `B1Array.released`):** Can a pooled array be recycled while still referenced (e.g., returned from function, stored in global/static/object/exception, captured in closure, frozen in `B1Snapshot`, passed to a throwing destructor or error handler, recursive variadic calls, fibers)? Check stale fields (`nextCursor`, `lastKey`, `hasCounted`, `packed`, `cursor`, `refcount`, `inGcRoots`, `gcSlot`, `values`) on recycle!
   - **1-entry array lookup cache (`issetBytes` -> `hasBytes` -> `dim`):** Stale hit or stale miss after ANY mutation (insert, overwrite, unset, unshift, shift, pop, sort, CoW copy, numeric-string keys like `'0'`/`'1'`, `null` values, `B1Ref` values)?

3. **`B1Bytes.Tail` + `concatLong` + `concat3` + `replace`:**
   - **`B1Bytes.Tail` CoW aliasing:** `$a = "x"; $a .= "y"; $b = $a; $a .= "z";` — does `$b` stay `"xy"`? What about `$a .= $a;`, `$a = $b; $b .= "1"; $a .= "2";`, `substr`, `strlen`, `hashCode`, array key lookup (`$arr[$a]`), `serialize`, `json_encode`, `B1Snapshot` freeze/restore, `preg_*`, `B1Bytes.equals`/`equalsSameHash` when one or both operands have a `Tail`?
   - **`concatLong` incremental hash:** Does it match full hash for all values (`-2..105`, `0`, negatives, `PHP_INT_MIN`, empty prefix, `Tail` prefix)?
   - **`concat3` / `concatBytesLongBytes`:** `__toString()` evaluation order, throwing `__toString()`, `D17` destructor timing of temporary objects!

4. **Cold-Branch Outlining (`B1Analysis.coldBranches`, `B1BytecodeEmit.Mode.COLD`, `B1CfgLayout`):**
   - Exceptions thrown inside a cold branch, `try/catch/finally`, `@` silence unwinding, deferred diagnostics, `return`/`break`/`continue`, `func_get_args()`, generators/fibers, forced `-Db1.outlineBudget=220`, `VerifyError`, `B1Lint` (`B1-01..B1-13`).

5. **D17 Reference Counting, GC, Owned-Temp Transfer, Return-Move, `pureLeaf`, `B1Object` Fast Paths:**
   - `B1Counted` + `hasCounted` + `B1CycleCollector`: Can a cycle or destructible object ever be skipped (`hasCounted == false` falsely) and leak or skip `__destruct()`? Can `B1Array.release`/`B1Object.release` release an object twice, release it prematurely, or miss `cycles.dropped`?
   - Owned-temp transfer (`forgetTemp`) & return-move (`Return(Read(deadLocalCv))`): What if a destructor throws, or `finally` modifies the local, or the variable is referenced/captured/global/aliased, or an exception occurs before the write completes?
   - `pureLeaf`: What if a leaf function triggers a user error handler, `__get`/`__set`/`__toString`/`ArrayAccess`, `D17` destructor, or has a discarded destructible return value?
   - `B1Object.cachedVars` (`get_object_vars`): Stale cache on dynamic write, declared write, `unset`, by-ref property boxing, `ksort`/`&$o->p`, CoW/clone, `B1Snapshot`, subclass visibility!
   - Direct own-slot `$this->prop` (`layout.exactOwner == owner`): Subclasses, shadowed private properties, typed properties, `unset($this->p)` then read/write (must trigger `__get`/`__set` or Undefined property!), `ksort`-boxed `B1Ref`, dynamic properties!

6. **Integrity & Invariants:**
   - Check zero benchmark hardcoding (no `WP_Hook`, `apply_filters`, `_wp_array_get`, `WP_Post`, etc. in `src/main`).
   - Check static invariants (0 Truffle/Graal imports in `core`/`b1`/`ir`/Truffle-free `ffi`, 0 `ThreadLocal`, 0 new `var` in `src/main`, 0 `B1Lint` violations, `PhpIrLowerer.lowerFile()` untouched).
   - Spot-check `bench/b1-week2/out-w35-final` logs/summary for authenticity.

## Deliverable
- Write your complete review report (clear verdict: **`PASS`** or **`NEEDS FIXES`** with exact P0/P1/P2 counts, minimal PHP repros, PHP 8.5.13 vs B1 outputs, and exact file:line root causes) to the report path specified in your launch prompt.
- Notify the coordinator when done with your verdict, P0/P1/P2 counts, top findings, and report path.
