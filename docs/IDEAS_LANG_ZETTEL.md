# CedarJam — Ideas from two personas: the language learner & the zettelkasten/Obsidian fan

> Companion to `ROADMAP.md` / `TASKS.md`. Those cover the **infrastructure already in flight**
> (wiki-links, backlinks, graph, SM-2 SRS, quiz modes, Anki, import, stats, command palette, sync).
> This doc deliberately lists only what those **don't** cover, seen through two power-user lenses.

## The core thesis

CedarJam today is really **two apps glued at the workspace**:

1. a **Markdown note graph** (zettelkasten world: files, `[[links]]`, backlinks, graph, canvas), and
2. a **structured learning DB** (vocab world: `DataCollectionRow` with translation / pronunciation /
   example / points / SM-2 state).

The roadmap improves each world separately. The **highest-leverage unbuilt ideas are the bridges
between them** — they're what no single competitor (Anki, Obsidian, Notion) does well together, and
they're the reason a learner *and* a note-nerd would pick this app.

The four bridges (detailed as the B-series below):
- **Sentence mining** — select a word in a note/PDF → make a vocab card with its sentence as context.
- **Dataview-style queries** — embed live tables/lists of collection rows inside notes.
- **Reviewable notes** — run the existing SM-2 loop over *notes*, not just vocab rows (incremental zettelkasten).
- **Canvas ↔ data** — drop note/row cards onto the existing whiteboard.

---

## A. Language-learner gaps (data model + study)

The row schema (`DataCollectionRow.sq`) has `name, translation, pronunciation, exampleSentence,
points` + SM-2 fields. Good start, but a serious learner hits walls fast:

- **L1 — Reverse / production cards.** Today a card only tests one direction. Add recognition
  (target→native) **and** production (native→target) as two schedulable directions per row. Big SRS
  win, near-zero new data. *(touches `ReviewScheduler`, `ReviewSessionOverlay`, SRS columns →
  per-direction state.)*
- **L2 — Cloze deletion.** `{{c1::...}}` over `exampleSentence` → sentence/grammar cards. This is
  *the* sentence-mining card type. *(new card kind in the review overlay + a tiny cloze parser in
  `core/domain`.)*
- **L3 — Audio / TTS.** `pronunciation` is text (IPA). Learners must *hear* words. Platform TTS
  (desktop: `say`/SAPI/JVM; Android `TextToSpeech`; iOS `AVSpeechSynthesizer`) + an optional audio
  attachment per row (reuse `imgRelativePath`-style `audioRelativePath`). Enables a **listening
  review mode**. *(needs a `language` tag on the workspace/collection to pick a voice.)*
- **L4 — Grammatical metadata, structured.** Gender (der/die/das), noun plural, verb aspect
  (RU perfective/imperfective), part of speech. Either typed columns or note frontmatter so it's
  filterable/queryable. Drives conjugation/declension drills later.
- **L5 — Leech surfacing.** The `lapses` column already exists and is populated — just surface
  "cards you keep failing" as a filter/badge and offer to reformulate them. Pure UI over existing data.
- **L6 — Per-language workspace profile.** "What am I learning?" → drives TTS voice, dictionary
  source, font, and script direction (RTL for Arabic/Hebrew). The app already ships `-ja` locale and
  20 UI languages; a *content* language is a different, missing axis.
- **L7 — Ruby / furigana / pinyin rendering.** Render `pronunciation` *above* `name` (ruby text) for
  CJK in reading mode and review. Natural fit given the existing `-ja` locale and `MarkdownReader`.
- **L8 — Inline dictionary lookup.** Select a word in a note/reader → popup gloss (Wiktionary /
  offline dict). One click "→ add as card" feeds B1. *(needs `core/net` fetch; offline later.)*
- **L9 — Known-word / coverage tracking.** Mark words known/learning/unknown; compute a text's
  "comprehension %" against your known set. This is the immersion crowd's headline metric and reuses
  the vocab DB you already have.

## B. The bridges (notes ⇄ learning DB) — the differentiators ★

- **B1 — Sentence mining / "make card from selection."** Select text in the Markdown editor,
  reader, PDF, or a subtitle line → create a `DataCollectionRow` with the selected word as `name` and
  the surrounding sentence auto-filled as `exampleSentence`, linked back to the source note via the
  existing `[[wiki-link]]` / `fileRelativePath` machinery. This is the single feature that justifies
  having both worlds in one app. *(builds on `LinkResolver`, `createRow`, the v2 editor selection.)*
- **B2 — Dataview-style query blocks.** A fenced ```` ```cedarquery ```` block in a note that renders
  a **live** table/list of collection rows: *"words tagged `german` not reviewed in 30 days."* Bridges
  zettelkasten notes to the structured DB and is Obsidian's most-loved power feature. *(query parser
  in `core/domain` → existing aggregate/filter SQL → a render block in `MarkdownReader`.)*
- **B3 — Reviewable notes (incremental zettelkasten).** Reuse the SM-2 engine to schedule *notes* for
  review, not just vocab — "resurface this idea in N days," random-note, and a notes-due queue. The
  scheduler is pure and already tested; it just needs a second backing store keyed by file path.
- **B4 — Canvas ↔ data.** The whiteboard (`feature-canvas`, `compose-data-viz`) draws freehand today.
  Let it also hold **note cards and row cards** as movable nodes with `[[links]]` drawn between them —
  Obsidian-Canvas-style spatial thinking over your actual content. *(library is a read-only Maven dep —
  card overlay must live app-side, like the brush/zoom workarounds in `DialogCanvasStoreFactory`.)*

## C. Zettelkasten / Obsidian-power-user gaps

- **Z1 — Unlinked mentions.** Beyond backlinks (already built): find places where a note's title/alias
  appears as *plain text* and offer one-click linking. The feature Obsidian users miss most when it's
  absent. *(extends `BacklinkComputer` with a plain-text scan over `rawFileTextFlow`.)*
- **Z2 — Note aliases (frontmatter `aliases:`).** So `[[NYC]]` resolves to "New York City." Make
  `LinkResolver` and autocomplete alias-aware. Essential for a real zettelkasten; pairs with the
  already-deferred `[[target|alias]]` display-alias.
- **Z3 — Transclusion / embeds.** `![[note]]`, `![[note#heading]]`, `![[note^block]]` rendered inline.
  The parser already understands `#heading`/`^block` anchors — this is the *render* half (MOCs, atomic
  notes assembled into longer ones).
- **Z4 — Daily notes / journal + calendar.** Date-stamped capture is the zettelkasten habit engine.
  A "Today" button, a date template, and a small calendar in the left panel. *(new left-panel section —
  the wiring pattern is documented in the `left-panel-sections` memory.)*
- **Z5 — Templates.** New-note-from-template with `{{date}}`/`{{title}}` placeholders (vocab-entry
  template, book template, daily-note template). Multiplies capture speed; feeds L4/L6 structure.
- **Z6 — Nested tags + tag pane hierarchy.** `lang/german/grammar` as a tree in the tags pane.
  `DataTag` + the tags page already exist; this is hierarchy + display.
- **Z7 — Outline / outgoing-links panel.** Heading outline (ToC) and an "outgoing links" list to
  complement the backlinks panel — the other half of "what connects here."
- **Z8 — Graph: color by tag/type, time filter, orphans view.** Partially in roadmap E4.2; the
  learner-specific wins are *coloring by mastery* (new vs mature cards) and an **orphans** view
  (notes with no links) to prompt connecting.

---

## TODO

**Status (last refresh):** ✅ **21 of 21 done — the entire backlog is implemented.** All compile JVM + iOS,
three additive migrations (`8.sqm`, `9.sqm`, `10.sqm`) verified, ~33 unit tests, full en/ru/ja i18n.
⚠️ **None visually run yet** — implemented + compiling, but unverified on a device.

> **Batch follow-ups done (deferred halves of already-counted features):** Z2 aliases now appear as
> `[[ ]]` autocomplete suggestions; Z7's outline/ToC half shipped (see Z7b below); the E2.3 Study button
> now shows a live due-count badge ("Study (N)").

### ✅ Done

- [x] **L1** Reverse/production cards — *session-local* Forward/Reverse/Mixed direction in the review
      overlay (no schema change; prompt/answer flip). *Deferred:* per-direction persisted SRS state. `[M]`
- [x] **L4** Structured grammatical metadata — `9.sqm` adds nullable `partOfSpeech` + `gender` to
      `DataCollectionRow` (migration verified). Threaded through the full row-edit chain (`updateObject`,
      `CollectionRowDTO`, `UpdateDataCollectionRowRequest` + `mapToUpdateRequest`, `toDTO`, `createRow`).
      UI: two editable fields on the row page + a "der · noun" line on the review-card reveal.
      *Deferred:* language-aware gender picker; data-grid columns; import mapping. `[M]`
- [x] **L5** Leech surfacing — in-session leech badge (`lapses >= 4`) on the review card.
      *Deferred:* a leech filter/list on the collection page. `[S]`
- [x] **L6** Per-collection language profile — first additive DB change: `8.sqm` adds nullable `language`
      to `DataCollection` (migration verified). Threaded DTO→storage→env (`updateCollectionLanguage`); set
      via a "Language" entry in the collection options menu (reuses `dialogSelectOptionsService` +
      shared `appLanguages`, "—" clears). *Deferred:* workspace default; wire into TTS/dict/auto-ruby. `[S]`
- [x] **L7** Ruby/furigana/pinyin — reusable `core/ui` `RubyText` (word-level, script-agnostic) renders
      `pronunciation` above the word on the review-card reveal (forward = reading aid under the meaning;
      reverse = the word shown big with furigana). *Deferred:* sentence-level furigana markdown syntax for
      the reader; ruby in the data-grid word cell. `[S]`
- [x] **Z5** Templates — pure `NoteTemplate` model + `renderNoteTemplate` (`{{title}}`/`{{date}}`/`{{time}}`,
      unit-tested) with 4 built-ins (Blank/Daily/Vocabulary/Book). Creating a note in a folder now opens a
      template picker (Blank first, so a plain note stays one tap); `DialogSelectOptionsService` wired into
      the workspace component via Metro. i18n en/ru/ja. *Deferred:* user-defined templates (folder-based);
      sync the note H1 with later filename renames. `[S]`
- [x] **Z7** Outgoing-links panel — pure `OutgoingLinkComputer` (`[[ ]]` in document order, deduped,
      self-anchors skipped; unit-tested) + `ObsGraphEco.fileOutgoingLinksFlow` (reuses cached
      `rawFileTextFlow`) → a "Links from here" panel under the backlinks panel; missing links faded; click
      reuses `Intent.OpenWikiLink`. i18n en/ru/ja. The heading **outline / ToC** half shipped too (Z7b). `[S]`
- [x] **Z7b** Outline / ToC panel — pure `HeadingParser` (ATX headings, skips frontmatter + fenced code;
      3 tests) + `ObsGraphEco.fileHeadingsFlow` → an "Outline" panel on the note page (indented by level,
      read-only structural overview). i18n en/ru/ja. *Deferred:* click-to-scroll (needs the block editor
      to expose a scroll-to-row API — same constraint as B1). `[S]`
- [x] **Z2** Note aliases — pure `parseNoteAliases` (frontmatter `aliases:` via `FrontmatterParser`,
      never throws) + `LinkResolver.Workspace.fileAliases` (defaulted) + a `resolveByAlias` step (after
      exact-path & title, before row/tag); unit-tested (3 cases incl. title-wins-over-alias). A cached
      `ObsGraphEco.fileAliasesFlow` (from `rawFileTextFlow`) feeds the editor + row `OpenWikiLink`; the
      backlinks, outgoing-links **and graph-edge** flows all build aliases inline — so `[[NYC]]` resolves
      everywhere consistently. Aliases also surface as `[[ ]]` autocomplete suggestions. `[M]`
- [x] **Z1** Unlinked mentions — pure `UnlinkedMentionComputer` (whole-word, case-insensitive scan that
      skips text already inside `[[ ]]`; `linkFirstMention` wraps the first plain hit; 5 unit tests) +
      `ObsGraphEco.fileUnlinkedMentionsFlow` (title **and** aliases as terms, reusing `rawFileTextFlow`).
      An "Unlinked mentions" panel under the outgoing-links panel: tap the name to open the source, tap
      **Link** to wrap the mention (`getNodeText` → wrap → `setNodeText`; flows refresh it away). i18n
      en/ru/ja. *Deferred:* a "Link all" bulk action; CJK word-boundary refinement. `[M]`
- [x] **B3** Reviewable notes (★ bridge) — 4th additive migration `10.sqm` adds a `NoteReview` table
      (relativePath PK + SRS columns; verified). `NoteReviewDTO` + `toCardState()` reuse the existing pure
      `ReviewScheduler`; storage/env get `getNoteReviewFlow` + `upsertNoteReview`. On the note page a
      `NoteReviewBar` shows the SRS status (New / Due / "Next in N d") + Again/Hard/Good/Easy — the first
      grade schedules the note, later grades reschedule via SM-2 (`GradeNote` intent; reactive flow updates
      the bar). i18n en/ru/ja. *Deferred:* a cross-workspace "notes due" queue/entry point (`getDueCount`
      query already added); cleaning up `NoteReview` rows on note rename/delete (`deleteByPath` added). `[M]`
- [x] **L3** TTS — `expect object KTts.speak(text, langCode)` (core/ui, mirrors `KVibrator`) with actuals:
      desktop = macOS `say` (**actually speaks when you run desktop on a Mac**), Android = `TextToSpeech`
      via `AppServiceLocator` context, iOS = AVFAudio `AVSpeechSynthesizer` (compile-verified — the symbols
      are in `platform.AVFAudio`, not AVFoundation). A 🔊 button on the review-card reveal speaks the word
      in the collection's L6 language. *Deferred:* audio attachment per row; a dedicated listening review
      mode; Android TTS init-timing polish. `[L]`
- [x] **L9** Coverage — pure `CoverageComputer` (portable `Char.isLetter` tokenizer, frontmatter-stripped;
      `CoverageResult.percent`; 4 tests) + `ObsGraphEco.fileCoverageFlow` (note text vs. all collection-row
      names as the known-word set). A `CoveragePanel` on the note page shows "Coverage N% · known/total".
      i18n `coverage_label`. *Deferred:* a real known/learning/unknown per-word state; excluding function
      words; phrase (multi-token) matching. `[L]`
- [x] **B2** Dataview query blocks (★) — pure `CedarQuery` engine (`collection:` / `completed:` / `due`
      predicates, AND-ed; parse + execute; 3 tests) + reactive `ObsGraphEco.fileQueriesFlow` (runs each
      `/query …` line in a note against live rows + collections). `MarkdownReader.onResolveQuery` renders a
      `QueryBlock` (matching row names as clickable `row:` links), threaded `FileEdit` → page-file like the
      Z3 embeds. *Deferred:* tag predicates (need the tag-link join), table layout, more operators,
      in-editor live render. `[L]`
- [x] **L8** Dictionary lookup — pure `DictionaryParser` (Free Dictionary API JSON → `DictionaryEntry`;
      3 tests) + `DictionaryClient` (core/net, ktor GET) + `IDictionaryEnvironment`/`DictionaryEnvironment`
      + Metro binding (mirrors the Anki integration's shallow DI). A "Dictionary" button on the collection
      page opens a lookup overlay: type a word → search **in the collection's L6 language** → preview
      definition + phonetic → "Add card" creates a row (name/translation/pronunciation). i18n en/ru/ja.
      ⚠️ The live network fetch can't be verified here (parsing is). *Deferred:* selection-triggered lookup
      (shares B1's blocker); set `partOfSpeech` on the created row; multi-definition picker. `[M]`
- [x] **Z8** Graph color-by-mastery — `GraphFilter.isColorByMastery` + a `masteryColorsFlow` that colours
      collection-row nodes by SRS maturity (new = blue, learning = amber, mature = green, by `intervalDays`),
      merged into `coloredGraphNodesFlow` (overrides group colours when on). A "mastery" toggle in the graph
      settings panel; the **orphans** view already existed (`isOrphans`). *Deferred:* a time-based filter;
      colouring note nodes by `NoteReview` (needs B3 data threaded into the graph). `[M]`
- [x] **Z6** Nested tags — a tag named `a/b/c` now nests in the tag pane (group nodes `a` → `b`, leaf
      tag `c`) via a new `FileTreeItemPresentationData.TagGroup` + a `buildNestedTagItems` tree builder.
      Groups expand/collapse via the existing `openedDirectories` mechanism; leaf tags navigate as before;
      a tag that's also a prefix keeps its `Tag` data **and** holds children. *Deferred:* group-level
      rename/create; a distinct group icon. `[M]`
- [x] **Z3** Transclusion / embeds — pure `EmbedComputer` (`![[note]]` / `![[note#heading]]` /
      `![[note^block]]`; heading-section + block extraction; 3 tests) + reactive `ObsGraphEco.fileEmbedsFlow`
      (precomputes `rawInner → content` from the cached `rawFileTextFlow`, so the reader resolves embeds
      **synchronously**). `MarkdownReader` gained `onResolveEmbed`; a whole-row `![[ ]]` renders as a
      bordered `EmbedBlock` (heading lines bold, inner `[[links]]` still clickable, "⚠" when unresolved).
      Threaded `State.embeds` → `FileEdit` → reader. *Deferred:* nested/recursive embeds; live update while
      typing (refreshes on save, like the other note flows). `[M]`
- [x] **Z4** Daily notes — a "Today" button on the home page opens today's daily note (named by ISO
      date), creating it from the Z5 **Daily** template (via `renderNoteTemplate` + `createFileNode`) when
      it doesn't exist yet, then navigating to it. i18n `today` en/ru/ja. *Deferred:* the left-panel
      **calendar** for browsing/jumping to past daily notes; a configurable daily-notes folder. `[M]`
- [x] **L2** Cloze deletion cards — pure `ClozeParser` (`{{c1::answer}}` / `{{c1::answer::hint}}` →
      blanked `question` + filled `answer`; 4 unit tests) + a 4th **Cloze** review mode in the overlay.
      When a card's example has cloze markup the prompt becomes the blanked sentence; reveal shows the
      filled sentence + the word + translation; grades feed the same SM-2 loop. Non-cloze cards fall back
      to flashcard. i18n en/ru/ja. *Deferred:* per-cloze cards (c1/c2 as separate cards); a dedicated
      cloze field instead of reusing `exampleSentence`. `[M]`

### ☐ Remaining (value-ordered)

- [x] **B4** Canvas note/row cards — the canvas already had note cards (`ShapeData.FileNode`) + connections
      (`AddConnection`); the gap was **row cards**. Added `ShapeData.CollectionRow(rowId, collectionId, label)`
      + `Intent.PickRowCard` (a row picker via `DialogSelectOptionsService`, DI-cascaded through
      `canvasDialogScopeFactory`) + `AddRowShape` + a render branch (shows the label) + a toolbar button.
      The lib handles drag/zoom/persistence; cards can be connected like the rest. *Deferred:* a distinct
      toolbar icon; click-to-open the row; auto-link cards by their existing graph edges. `[L]`
- [x] **B1** Sentence-mining (★, unblocked) — editor selection is reported via a new
      `RowCallbacks.onSelectText` (`MarkdownRowItem` computes the highlighted substring in `onValueChange`;
      `MarkdownEditor` forwards it with interface delegation). `FileEdit` keeps the last non-empty selection
      + a "+ card" button → `Intent.MakeCardFromSelection` → a collection picker
      (`DialogSelectOptionsService`, DI'd into page-file) → `createRow(name=word, exampleSentence=sentence,
      fileRelativePath=source)`. *Deferred:* reader/PDF/subtitle sources; auto-detect the sentence boundary
      (currently the whole block); pre-fill translation via L8. `[L]`
