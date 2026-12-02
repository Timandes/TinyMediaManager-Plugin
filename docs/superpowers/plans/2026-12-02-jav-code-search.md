# JAV Catalog-Code Search Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Search JAV by reliably extracted catalog code with exact TPDB identity validation and one original-title fallback.

**Architecture:** A pure parser produces normalized identity candidates. JavSearch owns code-first routing with an injected network search operation; the existing provider maps its outcome into tinyMediaManager results. Controller validates search HTTP responses before returning data.

**Tech Stack:** Java 17, Maven, JUnit Jupiter, existing Retrofit/OkHttp and tinyMediaManager APIs.

**Spec:** docs/superpowers/specs/2026-12-02-jav-code-search-design.md

## Global Constraints

- Java 17 compatibility, existing Maven project and tinyMediaManager 5.x API.
- Pure Java parser; JUnit only as a test dependency.
- Scene and Movie mode keep their original query behavior.
- Preserve the exact original query for one fallback search.
- English Conventional Commits, no Co-Authored-By trailers.
- No installation, media changes, push or merge in this source task.

## Review Focus

- A codec, date or unsupported attached suffix must not become a shorter valid identity: parser negative tests in Task 1.
- Multiple overlapping or distinct codes must not select an arbitrary first code: deduplication/ambiguity tests in Task 1.
- Site-qualified IDs must not match an identical numeric pair from another site: site-aware fixtures in Task 2.
- API errors and malformed bodies must not silently trigger fallback: response validation tests in Task 3.
- Equal-ranked matches, null posters/dates and invalid scores must not lose valid entries or crash the provider: mapper tests in Task 3.

---

### Task 1: Catalog-code parsing

**Files:** Modify pom.xml; create src/main/java/org/tinymediamanager/scraper/tpdb/JavCodeParser.java; create src/test/java/org/tinymediamanager/scraper/tpdb/JavCodeParserTest.java.

**Interfaces:** Produces static List<Code> extract(String query), record Code(String value, String site), and boolean matches(Code code, String externalId, String siteName). Task 2 consumes this API; matching tests belong to Task 2.

- [ ] Add JUnit Jupiter 5.11.4 and Surefire 3.5.2, UTF-8 and Java release 17 to Maven. Run baseline before behavioral edits.
- [ ] Write parameterized literal assertions for all seven spec acceptance cases and negatives: X265/1080P, bare numeric IDs, 118ABP00548, unknown attached suffixes, split numeric prefixes and distinct-code ambiguity. Include normalization and leading-zero tests.
- [ ] Run the parser tests and confirm failure because parsing does not yet exist.
- [ ] Implement extract(String) with ordered bounded patterns, overlap suppression, identity-preserving normalization and candidate deduplication. Code.site is null for ordinary codes and explicit canonical site for site-qualified pairs. Do not collapse CARIBBEAN to CARIB.
- [ ] Run the full Maven tests and commit as feat(parser): extract JAV catalog codes from search queries.

### Task 2: Exact-code search and original-query fallback

**Files:** Create JavSearch.java and JavSearchTest.java in the same production/test packages; modify entities/SceneEntity.java and JavCodeParser.java.

**Interfaces:** Consumes JavCodeParser.extract/matches. Produces JavSearch(SearchOperation).find(String original, TpdbApi.SceneType type) returning Outcome(List<SceneEntity> scenes, boolean exactCodeMatch). SearchOperation.search(String, SceneType) throws ScrapeException is the network boundary; provider passes api::searchScenes.

- [ ] Write failing tests with literal DTO fixtures and recorded query arguments: exact ABP-548 excludes ABP-348, absent exact match calls original once, unknown/multiple codes skip code lookup, identical original/code avoids repeat, non-JAV passes through, and failures propagate without fallback. Assert external_id deserialization through real Gson and site-qualified matching with wrong/missing site fixtures.
- [ ] Run tests to confirm failure for the missing behavior.
- [ ] Add external_id mapping, identity matching and JavSearch routing. Deduplicate repeated UUIDs, preserve distinct UUIDs for one code, and return original-query results unfiltered when fallback is needed.
- [ ] Run full Maven tests and commit as feat(search): prefer exact JAV codes with title fallback.

### Task 3: Provider, HTTP validation and release verification

**Files:** Modify TpdbMovieMetadataProvider.java, service/Controller.java, pom.xml and README.md; add provider/HTTP behavior tests under src/test/java.

**Interfaces:** Provider consumes JavSearch. Mapper can be a focused package-local production component if necessary to keep mapping independently testable. HTTP response validator consumes Retrofit Response<T> and throws IOException for unsuccessful, empty or malformed search responses.

- [ ] Write failing tests for score range, original-title similarity, equal-score distinct IDs, absent posters/dates, search HTTP 401/429/500, missing body/data, and valid empty data.
- [ ] Run tests and verify the expected failures before changes.
- [ ] Delegate provider searches through JavSearch; map exact scores as 1.0 and fallback scores through calculateScore(options), clamp to [0,1], handle optional artwork/date, and preserve equal-score distinct results. Add strict search response validation to Controller.
- [ ] Update README with search behavior, formats, fallback semantics, tests/build commands and the separate status of local parsing versus TPDB coverage. Set fork artifact version 2.1.3-SNAPSHOT.
- [ ] Run mvn clean verify, inspect JAR contents and Java class version, verify installed plugin remains unchanged, and perform an authorized live read-only ABP-548 smoke test with credentials outside git. Commit as fix(scraper): validate responses and normalize search scores.
- [ ] Obtain an independent whole-branch review, resolve material findings with regression tests, and report fork URL, local path, remotes, branch, test results and build artifact. Keep push/merge for a later request.
