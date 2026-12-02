# JAV code search verification

## Result

- `mvn clean verify`: 108 tests, 0 failures, 0 errors, 0 skipped.
- Java 17 bytecode (major version 61), service provider entry intact, no bundled tinyMediaManager runtime or JUnit classes.
- Unit tests compile against the upstream-provided tinyMediaManager 5.1.5 API.
- Live read-only smoke against tinyMediaManager 5.3.5: original mixed-language ABP-548 filename produced exactly one `ABP-548` request, one exact external_id match, and score 1.0.
- Existing installed 2.1.2 plugin SHA-256 is unchanged. The new JAR has not been installed.
- `git push --dry-run origin feature/jav-code-search` succeeded. No branch or implementation commits were pushed.

## Independent review and regression fixes

A read-only independent review found four material boundary defects. Reproduction tests were written first and produced 17 failing assertions across 108 tests before the fixes; the final full suite is green.

1. Crossing site-qualified identities were incorrectly suppressed by overlap handling. Only fully contained shorter matches are now suppressed; crossing identities remain ambiguous.
2. Calendar years could be extracted as generic serials. Valid calendar date spans are now excluded from generic code matching.
3. Numeric file ordinals could suppress an explicit following code. Descriptive split-prefix exclusion is narrower and preserves ordinary ordinal-prefixed codes.
4. Nonempty API data containing no usable IDs could masquerade as an ordinary miss. Such responses now raise an error; valid empty arrays and mixed arrays with identifiable releases remain supported.

No minor findings were deferred. Missing external_id with a usable TPDB ID remains eligible for original-title results, as designed.

## Subsequent integration

On 2026-12-02, after the user confirmed the deployed behavior and requested mainline integration, the feature was merged into `main` with merge commit `1e75a3c`. All 108 tests passed again on the merged tree, and the merge was pushed successfully to `Timandes/TinyMediaManager-Plugin:main`. The no-push statement in the original verification result above records the state before this later request.

## Decisions

- Use the fresh clone and feature branch requested by the user rather than creating another worktree. Existing work is isolated; the checkout is intentionally retained.
- Execute the agreed design inline after the user's explicit instruction to clone and modify, rather than requiring another plan approval. The repository contains the design, plan, tests and review record for inspection.
- Do not invent additional site aliases without verified mappings. This preserves identities; an unrecognized alias may need original-title fallback.
