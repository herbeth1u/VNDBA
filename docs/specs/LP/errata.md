# Lot LP - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-31

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | The addresses that the API can feed get three lots, L17 (quotes), L18 (producer pages) and L19 (tag and trait pages, link to the list of the user), in 5.0.0 and before L16. Before: a section "Candidates without a lot" of the roadmap. Q12, the inventory, step 1 and SPEC-21 say so. | Without a lot, these features stay open points forever. | Decision of the owner (owner, 2026-12-31, review of the pull request 234). | L16, which needs the three lots; L17, L18, L19 |
| E2 | Step 1 also corrects the open point of `docs/specs/L8/README.md` on the format of the description: deferred to LP, not to L9. | The section "Out" of the same file already names LP. | Contradiction inside one document, and decision of the owner (owner, 2026-12-31, review of the pull request 234). | L8, L9 |
| E3 | Step 1 also changes `.claude/skills/review-against-rules/SKILL.md`, whose range stopped at `ARCH-NAV-14`, the status line of ADR 0036, and the known risks of LP in `docs/process/lots.md`. | A skill that does not know a rule is out of date; an amended record names the one that amends it; the known risks pointed to the corpus criteria, which step 1 removes. | Contradiction between two documents: [steps](steps.md#what-step-1-writes), and the section "Keeping the skills in sync" of `.claude/skills/README.md`. | LP only |
| E4 | The requests of `DescriptionContractTest` also send `User-Agent: VNDBA-contract-test`. | The contract tests of the project name themselves to VNDB, and the list of headers of this test did not say it. | Contradiction with the section "Contract tests (lot L2)" of `docs/api/fixtures-and-tests.md`, and decision of the owner (owner, 2026-12-31, pull request 235). | LP only |
| E5 | `FormattedTextUi` has `@Immutable` in the block 2 of the contracts. | Without it, `checkComposeStability --strict` fails in `:feature:vndetails`: the class is stable in its own module, and not in the module that fills it. | Contradiction with `ARCH-STATE-12` and with the criterion 3 of [tests](tests.md#acceptance-criteria): the task fails without the annotation, and passes with it. | L9, which uses the same type |
