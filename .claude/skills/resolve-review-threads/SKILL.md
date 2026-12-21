---
name: resolve-review-threads
description: Handle the GitHub review of a pull request that is already open. Use it as soon as the owner says a pull request "has been reviewed" or has review comments, or asks to address, fix, answer or resolve review threads. It analyzes each unresolved thread, fixes the legitimate ones, pushes, replies with the commit hash, resolves the thread, and keeps the pull request description and the documents consistent. It stops and explains when a thread is not legitimate. Not for writing a review (that is review-against-rules) and not for opening a pull request (that is lot-workflow).
---

# Resolve review threads

Read first: `AGENTS.md`, `docs/process/workflow.md` (pull requests, definition of done), and the documents of the areas the threads touch.

## 1. Collect
1. Find the pull request: the one of the current branch, or the number the owner gives. Check out its branch and make sure it matches `origin`.
2. List the threads with `gh api graphql`. Pass values as variables (`-f owner=`, `-f name=`, `-F number=`), never inside the query: PowerShell strips inner double quotes, so keep `$` parameters in single quotes.
   `query($owner:String!,$name:String!,$number:Int!){repository(owner:$owner,name:$name){pullRequest(number:$number){reviewThreads(first:50){nodes{id isResolved isOutdated path line originalLine comments(first:20){nodes{databaseId author{login} body url}}}}}}}`
3. Read the review summaries and the pull request comments too (`gh pr view <n> --comments`): a request can sit outside a thread. Leave resolved threads alone. Replies in a thread are part of it.

## 2. Analyze (before touching code)
Give each unresolved thread one verdict and its reason, checked against the code at the commented line (use `originalLine` if the diff moved) and against the rule IDs and documents.
- Legitimate: a real defect, a broken rule ID, an unmet acceptance criterion, a document the code contradicts, or a simplification the rules allow.
- Not legitimate: the premise is wrong (the code already does it, the diff was misread), it contradicts a Decided rule or a decision record, it is outside the scope of the lot, or the fix would break a hard rule.
- Doubt: several fixes fit, the comment is a question, two rules conflict, or the fix changes a contract, a decision or the scope.

Doubt: ask the owner before any change, with the options and a recommendation (`PROC-6`). Not legitimate: do not fix, reply to or resolve the thread; explain to the owner, thread by thread, with file, line and the rule ID or document that shows it, and wait for the decision.

## 3. Fix
- One commit per thread, or one commit for threads that share a fix. Conventional Commits, in English (`PROC-4`), for example `refactor(vndetails): make the fetch functions internal`.
- Run the tests that concern each fix. Before pushing, run all tests and all guards with the three separate invocations of `docs/process/testing.md`, in that order (`PROC-5`, `QUAL-11`). A new guard must fail on a faulty sample (`QUAL-7`). A long command runs in the background.
- A fix that changes an architecture decision gets a decision record (`PROC-7`). A fix that contradicts a document updates that document in the same pull request. A hard rule that blocks the fix: stop and ask (`PROC-8`).

## 4. Push
`git push` on the pull request branch. Never push to `v5`, never force-push unless the owner asks (`PROC-3`). Read the short hash of each fix commit only after the push.

## 5. Answer and resolve
For each fixed thread, in this order:
1. Reply in the thread (`addPullRequestReviewThreadReply`, or `gh api repos/<owner>/<repo>/pulls/<n>/comments/<id>/replies`). The reply states what changed and why, in two or three sentences, with the commit hash as plain text so GitHub links it. If the fix differs from the suggestion, say so and why.
2. Resolve it (`resolveReviewThread` with the thread `id`), then query again and check `isResolved: true`.
- State only what you checked: before writing that something is used or unused, search its callers. A wrong reply is fixed by editing it, with the correction visible.
- Long bodies go through a temporary file (`-F body=@<file>`), deleted afterwards.

## 6. Keep the pull request consistent
- Read the current description, then edit it (`gh pr edit <n> --body-file <file>`) so that it matches the branch: modules touched, rule IDs, tests and guards with their result, open points, contradictions. Add the review fixes with their commits. Remove what is no longer true; keep what still is.
- Update the specification folder of the lot (`docs/specs/<lot-id>/`: contracts, tests, behaviour, errata) and the documents the fix changed, in the fix commit, so the reply carries the final hash.
- No secret and no personal data in a commit, a reply or the description (`PROC-10`).

## 7. Report
End with a table: thread, verdict, commit, status (resolved, waiting for the owner, not legitimate). Add the gates run with their result, whether the description was edited, and what stays open. Then stop: the owner merges.

## Never
- Resolve a thread without a pushed fix and a reply, or one the owner must decide.
- Merge, force-push unless asked, or push to `v5`.
- Fix a thread whose legitimacy is doubtful without asking, or answer in a language other than English (`PROC-9`).
- Edit or delete a comment of the reviewer, dismiss a review, or request a new one.
- Edit anything under `.claude`: it is rejected, and the owner copies skill drafts by hand.

## Stop and ask the owner if
- A thread is not legitimate, or the verdict is in doubt.
- A fix needs a new module, library or decision that is not specified.
- A document contradicts another, or a gate fails for a cause that is not clear.
- A thread asks for work that belongs to another pull request: write it as an open point, not as a fix.
