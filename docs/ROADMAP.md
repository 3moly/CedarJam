# CedarJam — Product Roadmap

> A local-first, multiplatform note-taking & learning app built on Compose Multiplatform.
> Core value: **turn notes, books, courses and vocabulary into a connected, studyable knowledge graph.**

This roadmap is grounded in the current code (modules under `core/`, `features/`, `pages/`).
It is organized around the five product pillars the app is really about:

1. **Connections** — links between everything (wiki-links, tags, collections, files, annotations).
2. **Learning** — studying words / courses / books with real review loops.
3. **Capture** — recording new books, courses, vocabulary fast.
4. **Progress** — evaluating what you finished and what's left.
5. **Sync** — fast, convenient, trustworthy multi-device sync.

---

## 1. Where the project is today

### Strengths (keep & build on)
- **Clean modular KMP architecture**: `core/{domain,storage,data,ui,navigation,net,coordinator}` + `features/*` + `pages/*`, MVIKotlin + Decompose + Koin/Metro + Essenty state restoration. New features slot in cleanly.
- **State persistence is a genuine differentiator** — open tabs, navigation tree, and even graph node positions survive restart (`readme.md` "Advantages").
- **A real knowledge graph already exists** — `core/domain/.../service/ObsGraphEco.kt` builds edges from file→file wiki-links, dir→file, collection→row, tag→tag, tag→row/file/annotation, annotation→row.
- **A working (if manual) sync engine exists** — `core/domain/.../usecase/SyncUseCase.kt` + `core/net/.../RemoteSyncRepository.kt` + the `IndexFile` index DB with content-hash dirty/new/deleted tracking and 25 MB chunked zip transfer.
- **A block-based Markdown editor (v2) exists** — `core/ui/.../markdown_editor/v2/*` with slash menu, frontmatter properties, document history, and a wiki-link highlight transformation.
- **Rich data model for learning** — `DataCollectionRow` already carries `translation`, `pronunciation`, `exampleSentence`, `points`, `currentProgress/progressMax`, `isCompleted`, image & file links.

### Gaps (mapped to the five pillars)

| Pillar | Gap found in code | Evidence |
|---|---|---|
| Connections | **Two inconsistent wiki-link parsers.** The graph uses a naive regex that appends `.md` and can't resolve aliases, sub-folders, or anchors; the better parser (`WikiLinkSyntax`) isn't wired into it. | `core/domain/.../func/extractLinks.kt` vs `core/domain/.../features/mdprops/WikiLinkSyntax.kt` |
| Connections | **No backlinks panel anywhere.** Edges are computed for the graph but never surfaced as "what links here" in the note/row/file views. | `ObsGraphEco.kt` builds edges; no consumer in `pages/page-file`, `page-collection-row` |
| Connections | **No clickable / autocompleting `[[ ]]` in the Markdown file editor.** Highlight only, no navigation, no typeahead, no unresolved-link creation. | `markdown_editor/v2/WikiLinkVisualTransformation.kt` (color-only, `OffsetMapping.Identity`) |
| Learning | **No spaced-repetition review loop.** `points` exists but there's no scheduling (`nextReview`, `interval`, `ease`, `lapses`) and no review/quiz session UI. Anki export exists but is a one-way bridge. | `DataCollectionRow.sq` has no SRS columns; `core/net/.../AnkiClient.kt` |
| Capture | **Slow path to add a book/course/word.** Rows are added via dialogs; no quick-add bar, no bulk/CSV/clipboard import, no "from web link → autofill". | `core/domain/.../dialog/DialogAddCollectionRowService.kt` |
| Progress | **Per-row completion only.** `isCompleted` + `currentProgress/progressMax` per row, but no per-collection %, no dashboard, no streaks, no "finished this week". | `DataCollectionRow.sq`; no aggregate queries in `ISqlStorage` |
| Filtering | **Search exists but views don't persist.** `SearchEngine` + SQL `LIKE` on name/translation; no saved filters, no cross-collection filter by tag/completion/progress, sort is client-side only. | `DataCollectionRow.sq` `searchPaginatedItemsByCollectionId`, `SearchEngine.kt` |
| Sync | **Manual, last-write-wins, conflict-lossy.** `determineAction` resolves conflicts by `modifiedTime` with no merge and no conflict UI; sync is user-triggered, single custom server, no background/auto/real-time. README says "No Sync for now". | `SyncUseCase.determineAction`, `readme.md` Pitfalls |
| Multiplatform | PDF view missing on Android/iOS; wasm is demo-only (no real FS); MIDI/Anki desktop-only. | `readme.md` Features matrix |

---

## 2. Design direction (cross-cutting)

The README admits "UI might look strange." Before piling on features, lock a **design system pass**:

- **Tokens, not magic numbers** — centralize spacing/typography/elevation in `core/ui` theme; one neumorphic surface spec, one focus-ring spec, light/dark parity.
- **Keyboard-first & command palette** — a single `Cmd/Ctrl-K` palette to jump to any note/collection/tag, run actions, and open the graph. This is the connective tissue for a "fast" app.
- **Consistent empty states & onboarding** — first-run workspace setup, empty-collection prompts, "create your first link" nudge.
- **Density modes** — comfortable / compact for the data tables and grids.
- **Reading vs editing modes** for Markdown — render `[[alias]]`, headings, checkboxes in reading mode; raw in edit mode.

---

## 3. Phased roadmap

Effort: **S** ≈ ≤1 day, **M** ≈ 2–4 days, **L** ≈ ~1 week+. See `docs/TASKS.md` for the granular backlog.

### Phase 0 — Foundation cleanup (unblocks everything) · ~1 sprint
Goal: one source of truth for links, and the plumbing the rest of the roadmap leans on.
- **E0.1 Unify wiki-link parsing** on `WikiLinkSyntax` (alias, `#heading`, `^block`, sub-folder paths); delete the naive `extractLinks`. **[M]**
- **E0.2 Link resolver service** — resolve a wiki target → file/row/tag id, with title-and-path resolution and an "unresolved" result. **[M]**
- **E0.3 Backlink index** — reuse `ObsGraphEco` edges to expose `backlinksOf(id)` as a flow. **[S]**
- **E0.4 Design tokens pass** in `core/ui`. **[M]**

### Phase 1 — Wiki-links in Markdown (the explicit gap) · ~1 sprint
Goal: `[[ ]]` becomes a first-class, navigable link in the Markdown file editor.
- **E1.1 Clickable wiki-links** in the v2 editor (Ctrl/Cmd-click → navigate via the resolver). **[M]**
- **E1.2 `[[` autocomplete** — typeahead over notes/rows/tags with fuzzy match. **[M]**
- **E1.3 Unresolved link → create** — clicking a red link creates the note and links it. **[S]**
- **E1.4 Backlinks panel** in the file & collection-row views. **[M]**
- **E1.5 Reading mode** renders aliases and resolves links. **[M]**

### Phase 2 — Learning loop (study words / courses / books) · ~2 sprints
Goal: turn stored vocabulary into an actual study habit.
- **E2.1 SRS schema** — add `nextReviewTime`, `intervalDays`, `easeFactor`, `reviewCount`, `lapses`, `lastReviewedTime` to `DataCollectionRow` (migration). **[M]**
- **E2.2 Review engine** (SM-2/FSRS-lite) in `core/domain`. **[M]**
- **E2.3 Study session UI** — flashcard review (Again/Hard/Good/Easy), per-collection or cross-collection by tag/filter. **[L]**
- **E2.4 Quiz modes** — multiple-choice, type-the-answer, reuse existing `.mid` quiz scaffolding where it fits. **[M]**
- **E2.5 Two-way Anki** — import decks, keep export; map SRS fields. **[M]**

### Phase 3 — Capture & Progress · ~1.5 sprints
Goal: fast in, clear sense of "done".
- **E3.1 Quick-add bar** — one keystroke to add a word/book/course to the active collection. **[S]**
- **E3.2 Import** — CSV / clipboard / paste-list, and "paste a web link → autofill title/cover" for books & courses. **[M]**
- **E3.3 Progress dashboard** — per-collection completion %, streaks, "finished this week", points over time. **[L]**
- **E3.4 Aggregate queries** in `ISqlStorage` to back the dashboard. **[M]**

### Phase 4 — Connection UX · ~1.5 sprints
Goal: make the graph the place you *navigate*, not just admire.
- **E4.1 Local graph** — neighbors-of-current-note mini graph in the side panel. **[M]**
- **E4.2 Graph filters that persist** — by tag, type, completion, depth; saved as named views. **[M]**
- **E4.3 Saved smart filters** for collections (tag + completion + progress), shown as virtual collections. **[M]**
- **E4.4 Command palette** `Cmd/Ctrl-K`. **[M]**

### Phase 5 — Sync v2 (fast, convenient, trustworthy) · ~2–3 sprints
Goal: the README line "No Sync for now" becomes "Sync that just works."
- **E5.1 Auto/background sync** with debounce + file-watch; status chip in the toolbar. **[M]**
- **E5.2 Conflict resolution UI** — keep-both / pick-side / 3-way for text; stop silent last-write-wins data loss. **[L]**
- **E5.3 Delta sync** — per-file content-hash diff already exists; avoid full-zip round-trips for small edits. **[M]**
- **E5.4 Pluggable backends** — keep the custom server, add WebDAV/S3/folder-sync so users aren't locked in. **[L]**
- **E5.5 Conflict-safe SQLite sync** — the app DB (`moly3/sqlite.db`) syncing as a blob is the riskiest part; move shared metadata to per-record, mergeable storage or CRDT. **[L, research]**

### Phase 6 — Multiplatform parity · ongoing
- **E6.1 PDF view on Android/iOS.** **[L]**
- **E6.2 wasm**: graceful read-only / OPFS-backed workspace. **[M]**
- **E6.3 Mobile-first navigation** for `pages/*` (the tabbed desktop layout needs a phone story). **[L]**

---

## 4. Suggested sequencing rationale

Phase 0 → 1 first because **wiki-links in Markdown is the named gap** and everything connective (backlinks, local graph, command palette) depends on a single correct link resolver. Phase 2 (learning) is the app's reason to exist for vocabulary users and reuses the existing `DataCollectionRow` model with only a schema migration. Sync v2 is deliberately later: the current engine works manually, and conflict-safe sync is the highest-risk work — it benefits from a stable data model underneath it.

See `docs/TASKS.md` for the checkable backlog with file pointers and acceptance criteria.
