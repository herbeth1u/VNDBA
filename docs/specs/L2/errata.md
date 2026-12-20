# Lot L2 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-20

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | The Ktor client installs the standard `ContentNegotiation` plugin with `json(NetworkJson)`. Before: no Ktor plugin, and a decoding done by hand with `NetworkJson`. Changed in README (Compression row), contracts (`createHttpClient`), behaviour (`VndbApi` step 7), references (H3, H4 and the rejected alternative), tests (`GzipOnTheWireTest.theClientHasOnlyContentNegotiation`) and steps (catalog aliases and the `:core:network` dependencies). | Decision of the owner, 2026-12-20, in the review of PR 168: the standard behaviour is kept. The avoidance of the YAML stack was the main reason of the earlier choice, and the measurement below shows that R8 removes it. | Scratch project, release build with R8, Ktor 3.6.2: 0 YAML class in the dex with the plugin; the plugin adds 41,038 bytes (10.3 %) to a 400,278-byte APK (indicative). See [ADR 0022](../../decisions/0022-vndb-client-in-two-support-modules.md). | L2 (steps 2, 3 and 8), and every lot that reads a DTO. Criterion 7 stays as a check and is expected to pass. To align in step 3: the `Malformed` mapping of the plugin's exceptions, and the 2xx body read in [behaviour](behaviour.md) (the paragraph on reading the body) and `json` parameter of `VndbApi` in [contracts](contracts.md). |
