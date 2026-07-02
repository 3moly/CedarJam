# CedarJam — Task Backlog

Granular, checkable tasks behind `docs/ROADMAP.md`. Each task lists **where** (file/module), **what** (acceptance), and **size** (S/M/L).
Order roughly follows the phases; `★` = highest leverage.

---

## Phase 0 — Foundation cleanup

### ★ E0.1 Unify wiki-link parsing — `[M]` ✅ DONE
- [x] Make `WikiLinkSyntax` the single parser; extended `Match` with `heading`, `block`, `displayText`.
- [x] Deleted `core/domain/.../func/extractLinks.kt`; `ObsGraphEco.fileLinkEdgesFlow` now uses `WikiLinkSyntax.findAll(...)` with an `.md`-fallback that no longer mangles `[[file.png]]`.
- [x] Tests: `WikiLinkSyntaxTest` (alias, heading/block anchor, sub-folder, unicode, same-doc anchor) + updated `TextAnalyzer`.
- **Done:** graph edges and editor highlight come from one parser.

### ★ E0.2 Link resolver service — `[M]` ✅ DONE
- [x] `core/domain/.../service/LinkResolver.kt` + `ResolvedLink` (File/Row/Tag/Ambiguous/Unresolved, each exposing `graphId`).
- [x] Resolution order: exact relative path (with `.md` + source-folder relative) → unique note title → unique row name → tag name; ambiguity returns candidates.
- [x] Pure/snapshot-based (`LinkResolver.Workspace`) so it's unit-tested and drivable from graph or editor. Tests: `LinkResolverTest` (11 cases).
- **Done.**

### E0.3 Backlink index — `[S]` ✅ DONE
- [x] `List<GraphEdge>.incomingEdges(graphId)` helper (`GraphEdge.kt`) + `ObsGraphEco.backlinksOf(graphId): Flow<List<GraphEdge>>`. Tests: `GraphBacklinkTest`.
- **Done.**

### E0.4 Design tokens pass — `[M]`
- [ ] Centralize spacing / type scale / elevation / focus-ring in `core/ui` theme (`CJApplicationTheme`).
- [ ] Audit `core/ui/.../uikit/*` (CJButton, NeumorphicButton, CJTextField, CJSearchTextField…) to consume tokens; remove magic dp/sp.
- **Done when:** changing one token restyles consistently; light/dark parity verified.

---

## Wiki-link UX (user-requested) — modes, typed links, rename rewriting

### WL-1 Typed link syntax + kind-aware resolver ✅ DONE
- [x] `WikiLinkSyntax` parses a `tag:` / `row:` prefix → `LinkKind` (Auto/Tag/Row) + a `raw` field (so a click re-parse keeps the kind). `LinkResolver`: Auto = cascade, Tag = tag-only, Row = row-only. Click consumers pass `raw`. Tests in `WikiLinkSyntaxTest` / `LinkResolverTest`.
- Syntax: `[[Note]]` / `[[folder/Note.md]]` = file · `[[tag:Name]]` = tag · `[[row:Name]]` = row.

### WL-2 / WL-3 Link mode setting + UI + autocomplete ✅ DONE (needs app run)
- [x] `WorkspaceSettings.wikiLinkMode` (`ShortName` | `RelativePath`, default `RelativePath`) — serialized, defaulted so old settings.json still loads.
- [x] Settings toggle ("Wiki links: Short name / Relative path") in `feature-settings` general.
- [x] Autocomplete inserts per mode: files as short name or `folder/Note.md`; rows/tags always `row:`/`tag:`. "Missing-link" coloring made mode-agnostic.

### WL-4 Rewrite [[links]] on rename/move ✅ DONE (needs app run)
- [x] Pure `LinkRewriter` (tested, `LinkRewriterTest`): path-style links repointed to the new relative path (keeps `.md` shape); short-name links changed only when the file's name changed; tag/row untouched.
- [x] Hooked into `WorkspaceEnvironment.renameNode` — collects every old→new path (incl. directory children) and rewrites all markdown files.
- [ ] **Deferred:** also rewrite on the row/file `fileRelativePath` (row links), and a "confirm/undo" prompt.

## Phase 1 — Wiki-links in Markdown

### ★ E1.1 Clickable wiki-links in v2 editor — `[M]` ✅ MOSTLY DONE
- [x] `FileEdit.onWikiLinkClick` was a logging stub — now plumbed to `page-file` via `Intent.OpenWikiLink`.
- [x] `FileStoreFactory` resolves the target with `LinkResolver` (snapshot of files+rows+tags, `sourceRelativePath` = open file) and navigates: file → `fileManagerService.openFile`, row → `Route.CollRow`, tag → `Route.Tag`, unresolved → logged (E1.3 will create).
- [ ] **Deferred:** render unresolved links in a distinct "missing" color — needs resolution status piped into the stateless `MarkdownRowItem` (couples `core/ui` to workspace data). Pairs naturally with E1.3.
- **Status:** compiles (`:features:feature-file`, `:pages:page-file`); needs an app run to confirm navigation end-to-end.

### ★ E1.2 `[[` autocomplete — `[M]` ✅ DONE
- [x] Typing `[[` opens a typeahead popup (`WikiLinkMenu`, mirrors `SlashMenu`) over notes (by path) + rows + tags. Trigger/insert logic is pure & tested (`detectWikiToken`/`applyWikiToken`/`filterWikiSuggestions` in `WikiLinkSuggestion.kt`, `WikiLinkAutocompleteTest`).
- [x] Arrow keys move selection, Enter/Tab inserts `[[target]]`, Esc dismisses; suppressed inside code blocks. Candidates flow `page-file` store (`State.wikiLinkSuggestions`) → `FileEdit` → `MarkdownEditor` → `MarkdownRowItem`.
- [ ] **Deferred:** swap the substring filter for `SearchEngine` fuzzy ranking; alias insertion (`[[target|alias]]`).
- **Status:** compiles + unit-tested; needs an app run to confirm the popup UX.

### E1.3 Unresolved link → create — `[S]` ✅ DONE
- [x] Ctrl/Cmd-click on an `Unresolved` link creates `<target>.md` in the current file's folder (seeded with an `# H1`) via `createFileNode` and opens it (`FileStoreFactory.createAndOpenNote`).
- [x] "Missing" links render in a faded color (`linkColor @ 45%`): `WikiLinkVisualTransformation` now takes `knownTargets` (built from the autocomplete suggestions) and `unresolvedColor`.
- **Status:** compiles; needs an app run to confirm.

### ★ E1.4 Backlinks panel — `[M]` ✅ MOSTLY DONE
- [x] Correct backlinks computed via `LinkResolver` (not the mis-keyed graph edges): `BacklinkComputer.fileBacklinks` + `ObsGraphEco.fileBacklinksFlow(relativePath)` reusing the cached `rawFileTextFlow`. Tests: `BacklinkComputerTest`.
- [x] `BacklinksPanel` "Linked references" section under the Markdown editor in `pages/page-file` (files that link here + rows attached to the file); click navigates (file → open tab, row → `Route.CollRow`).
- [ ] **Deferred:** show the surrounding line as context; extend the panel into `pages/page-collection-row` (it already has a tags "Linked References" section).
- **Status:** compiles (`:pages:page-file`); needs an app run to confirm rendering/navigation.

> **Graph edge fix (done):** `ObsGraphEco.fileLinkEdgesFlow` was mis-keyed (targets `filenode: ${workspace.fullpath}/..` vs relative node ids) *and* only iterated directories (hidden by default → zero edges). Now it iterates files directly and resolves each link via `LinkResolver`, so edge ids match node ids and `[[tag:]]`/`[[row:]]` links connect to those nodes too.

> **Navigation fix (done):** wiki-link `.md` clicks did nothing because the handler only registered the file (`openFile`) without `navigator.navigate(Route.File(..))`. Added `openFileByRelativePath` (open + navigate) in `FileStoreFactory` for E1.1/E1.3/E1.4, and gave `CollectionRowStoreFactory.OpenWikiLink` the same resolve-and-navigate treatment.

### E1.5 Reading mode — `[M]` ✅ DONE (needs app run)
- [x] Pure `MarkdownInline` parser (`**bold**`/`*italic*`/`` `code` ``/`[[wiki]]` → spans), tested (`MarkdownInlineTest`, 7 cases).
- [x] `MarkdownReader` composable renders the document read-only with inline formatting, heading sizes, list/quote markers, and **clickable** `[[wiki links]]` via `LinkAnnotation` (alias shown, syntax hidden).
- [x] Edit / **Read** / Raw toggle in `FileEdit`.
- [ ] **Deferred:** interactive checkboxes; image rendering in read view.
- **Status:** compiles; needs a desktop run to confirm rendering + link clicks.

---

## Phase 2 — Learning loop

### ★ E2.1 SRS schema migration — `[M]` ✅ DONE
- [x] `DataCollectionRow.sq` + `migrations/7.sqm`: `nextReviewTime`, `intervalDays`, `easeFactor`, `reviewCount`, `lapses`, `lastReviewedTime` (all nullable → existing rows migrate as "new").
- [x] Extended `CollectionRowDTO` + `DataCollectionRow.toDTO()`; added `updateReviewState`, `getDueRows`, `getDueCount` queries.
- [x] **Persistence wired end-to-end:** `ISqlStorage`/`SqlStorage` + `IWorkspaceEnvironment`/`WorkspaceEnvironment` now expose `updateReviewState(UpdateReviewStateRequest)` and `getDueRowsFlow(collectionId, now)`.
- **Done.**

### ★ E2.2 Review engine — `[M]` ✅ DONE
- [x] `core/domain/.../service/ReviewScheduler.kt` — pure SM-2/Anki-style (`ReviewRating`, `CardState`, `ScheduledCard`, `CollectionRowDTO.toCardState()`).
- [x] Unit-tested (`ReviewSchedulerTest`, 8 cases: new-card grades, ease multiply, lapses, ease floor, whole-day rounding).
- **Done.**

### ★ E2.3 Study session UI — `[L]` ✅ DONE (needs app run)
- [x] `ReviewSessionOverlay` in `page-collection` — a "Study" button (`Intent.StartReview`) snapshots due rows via `getDueRowsFlow`, shows a flashcard (prompt = name → reveal translation/pronunciation/example), grades Again/Hard/Good/Easy.
- [x] Grading runs `ReviewScheduler` and persists through `updateReviewState` (`Intent.GradeReview`); `EndReview` closes. Session summary ("Reviewed N", "Nothing due").
- [ ] **Deferred:** re-queue "Again" cards within the same session; reveal the row image; cross-collection/tag review; live due-count badge on the button.
- **Status:** whole `:shared` module compiles & integrates; needs a desktop run to confirm the UX.

### E2.4 Quiz modes — `[M]` ✅ DONE (needs app run)
- [x] `ReviewSessionOverlay` gained a mode selector: **Flashcard / Choice / Typing**. Choice draws ≤3 distractors from other due cards; Typing checks the typed answer (case-insensitive) and reveals it. Both reveal correctness then reuse the Again/Hard/Good/Easy grading → scheduler. Cards without a translation fall back to flashcard.
- **Status:** `:pages:page-collection` compiles; needs a desktop run to confirm.

### E2.5 Two-way Anki — `[M]` ✅ DONE (needs AnkiConnect running to verify)
- [x] Pull direction added: `IAnkiEnvironment.fetchNotes(deckName)` + `AnkiEnvironment.fetchNotes` (ping → `requestPermission` → `notesInfoByDeck`, flattening Anki's `{name->{value,order}}` fields to `{name->value}`). `AnkiClient.notesInfoByDeck` already existed.
- [x] `Intent.ImportFromAnki` on `page-collection`: fetches `CedarJam::<collection>` deck, reconciles by note name (`Front`), creates only rows that don't exist locally (`Front`→name, `Back`→translation) so local edits aren't clobbered. Export (`ImportToAnki`) already upserts by `Front`. Both reachable from the collection options menu ("Export to Anki" / "Import from Anki").
- **Round-trips** content (name/translation) into/out of a collection. ⚠️ Needs Anki + AnkiConnect (`127.0.0.1:8765`) running to verify end-to-end — not exercised here.
- [ ] **Deferred:** map SRS scheduling fields both ways (Anki owns its own scheduler via `cardsInfo`; CedarJam's SM-2 state is separate — true bidirectional SRS needs a reconciliation design). Media/image fields.

---

## Phase 3 — Capture & Progress

### ★ E3.1 Quick-add bar — `[S]` ✅ DONE (needs app run)
- [x] Full-width quick-add input under the search bar in `page-collection`: type a name, Enter → `Intent.CreateCollectionRow` and clears for the next entry (no dialog).
- **Status:** compiles; needs a desktop run to confirm focus/Enter behaviour.

### E3.2 Import (CSV / clipboard / web link) — `[M]` ✅ PARTLY DONE (needs app run)
- [x] Pure `ImportParser` (tab / `;` / `,` columns → name/translation/pronunciation/example), tested (`ImportParserTest`, 7 cases).
- [x] "Import" button + `ImportRowsOverlay` on `page-collection`: paste, live row count, bulk-creates via `createRow` (`Intent.ImportRows`).
- [ ] **Deferred:** "paste web link → fetch title/cover" for books/courses (needs `core/net` fetch).
- **Status:** compiles; needs a desktop run.

### ★ E3.3 Progress dashboard — `[L]` ✅ DONE (needs app run)
- [x] `StatsDashboard` strip on `page-home`: Due · Done % · This week · Words · Lists · Points, fed by `getWorkspaceStatsFlow` via the home store `State.stats`.
- [ ] **Deferred:** per-collection breakdown, streaks, points trend chart.
- **Status:** compiles + integrates (`:shared`); needs a desktop run.

### E3.4 Aggregate SQL — `[M]` ✅ DONE
- [x] `DataCollectionRow.sq`: `getCompletedCount`, `getCompletedSince`, `getDueCountAll`, `getTotalPoints` (CAST-to-INTEGER for a clean non-null Long). `Flow<Long>` methods on `ISqlStorage`/`SqlStorage`.
- [x] `WorkspaceStats` model + `IWorkspaceEnvironment.getWorkspaceStatsFlow(now, since)` combining the counts + collections size.
- **Done.**

---

## Phase 4 — Connection UX

- [x] **E4.1 Local graph (done, needs app run)** — the graph FAB is already applied at the tab shell to every `IDialogGraphContainer` (incl. `FileComponent`), seeded with the open note via `GraphDialogInput.File`. Made it a true *local* view: added `GraphFilter.localDepth` + `ObsGraphEco.filterConnectionsWithinDepth` (undirected BFS), and reworked `DialogGraphStoreFactory` so the rendered nodes **and** connections come from the same depth-limited neighborhood (previously full connections were rendered against filtered nodes). Nested toggle = depth 1 (direct neighbors) vs depth 0 (whole component). Side panel (`FileMenuContent`) lists connected files/tags/rows/annotations.
  - [ ] **Deferred:** a depth slider in the graph UI to expose arbitrary `localDepth` (2,3,…) instead of the binary nested toggle.
- [ ] **E4.2 Persisted graph filters** — extend `GraphFilter` with saved named views (by tag/type/completion/depth); restore on open. `[M]`
- [x] **E4.3a Completion filter (done, needs app run)** — All/Done/To-do toggle on `page-collection`, server-side via a `:completed` param on the search/count SQL, threaded through storage→env→store, with a `CJToggler` UI. Resets to page 1 on change.
- [x] **E4.3b Tag filter (done, needs app run)** — `:tagId` subquery on search/count SQL; filters consolidated into one `(query, completed, tagId)` flow (keeps combine arity ≤5); reuses `DialogSelectTagService` to pick the tag; clearable tag chip in the UI.
- [x] **E4.3 Saved smart filters (done, needs app run)** — named saved views on `page-collection`: a `SavedViewsBar` (chips apply the stored `query`+`completion`+`tag` combo, ✕ deletes; "+ Save view" captures the current filters). Persisted in `WorkspaceSettings.savedViews` (new `SavedCollectionView` domain model, defaulted for old settings.json) via `setSettings`; loaded back through `getSettingsFlow` → `State.savedViews`. `CompletionFilter.fromCompletedLong` restores the toggle.
  - [ ] **Deferred:** a true progress-*range* filter (in-progress = started-but-not-done) — needs new `currentProgress`/`progressMax` SQL predicates threaded through storage→env.
- [x] **E4.4 Command palette (done, needs app run)** — `CommandPalette` overlay in `page-workspace`, opened by a toolbar search icon (store flag `isCommandPaletteOpen`); filters collections/tags/rows/notes by query; selecting navigates (`onNavigate` for collection/tag/row, `openFile`+`Route.File` for notes). Click-scrim to dismiss; search field auto-focused.
  - [x] Follow-up: global `Cmd/Ctrl-K` toggle via `onPreviewKeyEvent` on the `WorkspacePageContent` root (commonMain — parent preview intercepts even when a child field is focused; Esc closes the palette), and rows included.

---

## Phase 5 — Sync v2

> **Design plan written: [`docs/SYNC_V2_PLAN.md`](SYNC_V2_PLAN.md)** (plan-only, no sync code changed).
> Key insight: `IndexFileDto.lastSyncedHash` is already a 3-way merge **base**, so we can
> replace timestamp last-write-wins with a hash-vs-base truth table. Suggested order:
> E5.0 refactor+tests → E5.1 safe-only auto-sync → E5.2 conflict UI → E5.3 delta → E5.4 backends → E5.5 DB.

- [ ] **E5.1 Auto/background sync** — debounced trigger + file-watch; status chip driven by `SyncUseCase.sendingBranchFlow()`. `[M]`
- [ ] **★ E5.2 Conflict resolution UI** — replace silent timestamp last-write-wins in `SyncUseCase.determineAction` with a conflict list (keep-both / pick-side / 3-way text merge). `[L]`
- [ ] **E5.3 Delta sync for small edits** — skip full-zip round-trip when only a few small files are dirty (hashes already tracked in `IndexFile`). `[M]`
- [ ] **E5.4 Pluggable backends** — abstract `IRemoteSyncRepository` so WebDAV/S3/local-folder targets work alongside the custom server. `[L]`
- [ ] **E5.5 Conflict-safe app-DB sync** — `moly3/sqlite.db` currently syncs as a blob (highest data-loss risk); design per-record/CRDT metadata sync. `[L, research]`

---

## Phase 6 — Multiplatform parity

- [ ] **E6.1 PDF view on Android/iOS** (desktop-only today). `[L]`
- [ ] **E6.2 wasm graceful mode** — OPFS-backed or read-only workspace instead of demo-only. `[M]`
- [ ] **E6.3 Mobile navigation** — phone layout for the tabbed `pages/*` shell. `[L]`

---

## Tech-debt / quick wins (do alongside)
- [ ] Russian/English mixed comments in `SyncUseCase.kt`, `SyncStatus.kt` — settle on one language for shared code. `[S]`
- [ ] `SyncUseCase.determineAction` has dead branches (`if (dbRecord.isDirectory == 1L) {}`) and convoluted hash/time logic — refactor with a truth table + tests before E5.2. `[M]`
- [ ] Confirm `searchPaginatedItemsByCollectionId` (LIKE on name/translation) is index-backed for large collections; add FTS if needed. `[M]`
