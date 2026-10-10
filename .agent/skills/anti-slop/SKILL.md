---
name: anti-slop
description: Reject low-evidence, low-signal patterns, AI slop code, quadratic accumulator copies, and unsafe assertions. Install, configure, or enforce anti-slop quality rules.
---

# Anti-Slop: Reject Low-Evidence, Low-Signal Code

Anti-slop rejects low-evidence, speculative, and inefficient patterns ("AI slop") in codebases. It enforces deliberate, evidence-based coding, preventing quadratic overhead, redundant abstractions, and unsafe type coercions.

Reference: [dmmulroy/anti-slop](https://github.com/dmmulroy/anti-slop)

---

## 🚫 Core Anti-Slop Principles

### 1. No Acculating Spread & Quadratic Copies (`O(N²)`)
- **Anti-pattern:** Spreading objects/arrays in loops or `.reduce()` (`items.reduce((acc, x) => ({ ...acc, [x.id]: x }), {})` or `acc.concat([x])`).
- **Remedy:** Mutate a fresh, locally owned accumulator (`acc[x.id] = x; return acc;` or `acc.push(x)`), or use `Map` / direct indexing.
- **In Kotlin / Android:** Avoid repeated immutable list copying in tight loops (`list = list + item`). Use `buildList`, `toMutableList()`, or single-pass sequences.

### 2. No Chained Type Assertions & Type Laundering
- **Anti-pattern:** `value as object as User`, double force-casting to bypass compiler safety.
- **Remedy:** Validate at the boundary with schemas / parsers / type guards. Do not launder unknown types into known types without runtime proof.
- **In Kotlin:** Never use `foo as Any as TargetType` or abusive `!!` chains. Use safe casts `as?` or smart casts with sealed hierarchies.

### 3. No Conditional Empty Spreads
- **Anti-pattern:** `{ ...(condition ? { prop } : {}) }`.
- **Remedy:** Assign properties directly or construct objects with explicit optional fields.

### 4. Require Safety Comments for Type Assertions
- Whenever a non-trivial type assertion is strictly necessary, provide an explicit justification comment directly above it:
  ```ts
  // SAFETY: parseUserId validated the identifier before branding it.
  const userId = value as UserId;
  ```
  ```kotlin
  // SAFETY: Validated non-null and verified in caller MediaStore query
  val uri = ContentUris.withAppendedId(contentUri, id)
  ```

### 5. Avoid Redundant Iteration & Method Chaining
- **Anti-pattern:** Unnecessary chained `.filter().map()` creating intermediate collections when a single pass or iterator helper suffices.
- **Remedy:** Single-pass transformations (`flatMap`, single reducer, or lazy sequences / Streams).

### 6. No Unknown Parameter Laundering & Widening
- Preserve inference instead of prematurely widening known types to `unknown` or `object` and asserting them back.

---

## 🛠️ Oxlint Anti-Slop Plugin Installation & Usage

When installing anti-slop Oxlint rules in a JavaScript/TypeScript project:

1. **Vendor the Plugin**:
   Copy entry points to `tools/oxlint/anti-slop/`.
2. **Install Matching Dependencies**:
   Match installed `@oxlint/plugins` version to exact `oxlint` version.
3. **Register Rules**:
   Enable core generic rules in `oxlint.config.ts` or `.oxlintrc.json`:
   - `oxc/no-accumulating-spread`: `"error"`
   - `anti-slop/no-array-filter-map`: `"error"`
   - `anti-slop/no-reduce-accumulator-copy`: `"error"`
   - `anti-slop/no-chained-type-assertions`: `"error"`
   - `anti-slop/no-conditional-empty-object-spread`: `"error"`
   - `anti-slop/no-known-value-widening`: `"error"`
   - `anti-slop/no-module-mocking`: `"error"`
   - `anti-slop/no-object-parameters`: `"error"`
   - `anti-slop/no-reflect-apply`: `"error"`
   - `anti-slop/no-reflect-get`: `"error"`
   - `anti-slop/no-runtime-typeof`: `"error"`
   - `anti-slop/no-unknown-parameters`: `"error"`
   - `anti-slop/no-unknown-returns`: `"error"`
   - `anti-slop/no-unknown-type-aliases`: `"error"`
   - `anti-slop/no-unsafe-dictionary-type`: `"error"`
   - `anti-slop/no-widen-then-assert`: `"error"`
   - `anti-slop/require-readable-spacing`: `"error"`
   - `anti-slop/require-safety-comment-for-type-assertion`: `"error"`
