# JAV catalog-code search design

## Intent and scope

Find Japanese releases from existing mixed-language filenames in JAV mode, without renaming media. Preserve the exact original query for one fallback search. Scene and Movie mode keep their original query behavior. The user approved code-first search, full-title fallback, and the seven acceptance cases below, then requested implementation in a new Projects checkout of their GitHub fork.

## Approaches

Chosen: extract a catalog code first, query JAV, retain exact identities, and fall back to the original query if none match. Considered: full-title first and code second; rejected because these filenames routinely return no results for the full title. No changes to tinyMediaManager itself or external parser service are needed.

## Parsing contract

Normalize a copy using Unicode NFKC, Locale.ROOT uppercase, and common dash normalization. Never modify the original query. Preserve bracket contents, all significant digits, and multi-part serials. Known technical tags are not identities. Use ASCII alphanumeric boundaries rather than Unicode word boundaries so adjacent Japanese/Chinese text is permitted.

Recognize longest specific formats before generic ones: FC2 with optional PPV; HEYZO; HEYDOUGA; prefixed multi-part site IDs (1PONDO/1PON, CARIB, CARIBBEAN, CARIBPR, 10MUSUME, PACOPACOMAMA); explicit TOKYO-HOT codes; known mixed prefixes T28/S2M/S2MBD/3DSVR; registered numeric-leading families; and generic 2-10-letter prefixes with 2-6-digit serials. Generic separators are hyphen, underscore, space, dot, or absent. Do not concatenate separate words to invent numeric-leading prefixes. Do not strip DMM supplier digits or leading zeros. An unknown attached letter suffix is not silently discarded. Supported separated media suffixes do not become part of the identity.

Collect candidates, suppress shorter matches inside a recognized specific code, deduplicate identical identities, and only use code-first lookup when exactly one identity remains. Multiple distinct codes and unknown formats use the original query. Never infer a site from an unqualified numeric pair. CARIBBEAN remains distinct from CARIB until an explicit mapping is verified.

## Matching and requests

Add external_id to SceneEntity. Compare parsed external_id identities, retaining site identity for site-qualified numeric codes. If an external_id is only the numeric pair, require a recognized matching site.name. Missing or malformed identity fields cannot count as exact matches. Retain all distinct TPDB UUIDs for the exact identity rather than arbitrarily choosing one.

For one code: make a single code query, filter exact identities, and return them if present. Otherwise issue one search with the unmodified original query, unless identical to the already-issued request. No candidates or ambiguity: query original once. Do not treat HTTP errors, rate limits, malformed responses, or transport failures as empty search results. No cross-mode fallback or alternative-query loop.

The mapper sets exact code matches to 1.0 and uses tinyMediaManager.calculateScore(options) for original-query results, ensuring finite scores in [0,1]. Handle absent artwork/date without losing otherwise valid results. Keep distinct results with equal scores.

## Acceptance cases

| Input | Candidate |
| --- | --- |
| [WMV]ONSD-770 吉沢明歩デビュー10周年記念 エスワン全80作品コンプリートBOX 48時間 | ONSD-770 |
| 1pondo-021022_027-HD | 1PONDO-021022-027 |
| Carib-102711-843-HD | CARIB-102711-843 |
| ABP-049 童貞くんとあやみちゃん.彩美旬果.1440p.x265 | ABP-049 |
| 102816-001-carib-1080p | CARIB-102816-001 |
| 438_emiri_01_hd | no candidate; original query |
| Caribbean-013117-363-HD | CARIBBEAN-013117-363 |

## Implementation constraints and verification

Java 17 compatibility, existing Maven project and tinyMediaManager 5.x API. Pure Java parser; JUnit only as a test dependency. Unit tests cover acceptance cases, normalization, identity preservation, false positives, multiple candidates, request order/bounds, error propagation, same-code duplicates, missing metadata and score ranges. Live checks use only the authorized TPDB service and token outside the repository; never save credentials or full API payloads in tracked files. Build a replacement JAR but do not install it or modify media as part of this source task.

## Repository and rollout

User fork: Timandes/TinyMediaManager-Plugin, origin git@github.com:Timandes/TinyMediaManager-Plugin.git, upstream ThePornDatabase/TinyMediaManager-Plugin. Work on feature/jav-code-search in the requested fresh checkout. English Conventional Commits, no Co-Authored-By trailers. Do not push or merge as part of preparing future push access.
