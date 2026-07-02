# Sync v2 — Design Plan (E5)

> **Status: PLAN ONLY.** No sync code has been changed. This document is for review
> before any edits land, because the sync path is the highest data-loss risk in the
> app (silent last-write-wins today; the app DB syncs as a single blob).

## 1. What exists today (grounding)

- **`SyncUseCase.determineAction(local: IndexFileDto?, server: FileItem?): SyncResult`**
  (`core/domain/.../usecase/SyncUseCase.kt`) — a *pure* function returning
  `Upload | Download | MarkSyncLocal | None`. Decisions are driven by
  `modifiedTime` comparisons plus `contentHash`, with several dead/convoluted
  branches (e.g. `hashMismatch || !local.isDirectory && localNewer && hashMismatch`,
  which is just `hashMismatch`).
- **`IndexFileDto`** (`core/domain/.../model/IndexFile.kt`) already carries:
  `contentHash`, **`lastSyncedHash`**, `serverSyncStatus`, `modifiedTime`, `size`,
  `isDirectory`. The presence of `lastSyncedHash` (the last hash we agreed with the
  server) means we **already have a 3-way merge base** and don't need timestamps to
  decide who changed.
- **`syncronize(...)`** packs dirty files into a zip and round-trips the whole
  archive through `IRemoteSyncRepository.upload(...)`.
- **`IRemoteSyncRepository`** (`core/net`) — the single backend seam (custom server):
  `upload`, `workspaceFiles`, `getServerWorkspaces`, `deleteWorkspace`.
- **`sendingBranchFlow(): Flow<UIState<SyncStatusChannel, String>>`** — already drives
  a status surface; `WorkspaceStore.State.syncStatus` consumes a `GetSyncStatus`.
- The app DB (`moly3/sqlite.db`) is just another file in the index → it syncs as an
  opaque blob (last-write-wins on the whole DB = silent loss of one side's rows).

## 2. Core idea: decide by **hash vs. base**, not by clock

Replace timestamp last-write-wins with a 3-way comparison using `lastSyncedHash` as
the base `B`, local `L = contentHash`, server `S = server.contentHash`:

| L vs B | S vs B | L vs S | Decision | Notes |
|--------|--------|--------|----------|-------|
| `=`    | `=`    | `=`    | **None (in sync)** | |
| `≠`    | `=`    | —      | **Upload** | only local changed |
| `=`    | `≠`    | —      | **Download** | only server changed |
| `≠`    | `≠`    | `=`    | **MarkSync** | both made the *same* edit |
| `≠`    | `≠`    | `≠`    | **Conflict** | both diverged → needs resolution |
| local missing | present, `S≠deleted` | — | **Download** (new) | |
| present, `L≠deleted` | missing | — | **Upload** (new) | |
| deleted locally | `S=B` | — | **Upload deletion** | |
| deleted locally | `S≠B` | — | **Conflict (delete/edit)** | |

`modifiedTime` becomes a *tiebreaker/UX hint only* (e.g. labeling "yours" vs "theirs"),
never the deciding factor. Directories never carry content conflicts.

## 3. Phased rollout (lowest risk first)

### E5.0 — Refactor `determineAction` to the truth table (prerequisite) `[M]`
- Extract a pure `SyncDecision.decide(base, local, server)` over a small explicit
  input model (`Hashes(base, local, server)`, `Presence`, `Deleted`, `isDirectory`).
- Add `SyncResult.Conflict(local, server, reason)` to the result set.
- **Tests first:** a `SyncDecisionTest` enumerating every row of the table above plus
  the delete/edit and create/create cases. This is the safety net for everything else.
- No behavioral change to the upload/download *mechanism* yet — `Conflict` initially
  maps to today's behavior (or to `None` + a logged warning) behind a flag, so the
  refactor is verifiable in isolation.
- Also: settle the mixed RU/EN comments in `SyncUseCase.kt` / `SyncStatus.kt` on
  English (tech-debt item).

### E5.1 — Auto / background sync `[M]`
- Debounced trigger (e.g. 2–5 s after the last file-watch event) + a manual "Sync now".
- Drive a status chip from `sendingBranchFlow()` (idle / syncing / conflicts / error).
- **Guardrail:** auto-sync only ever performs the *safe* actions (Upload-only-local-
  changed, Download-only-server-changed, MarkSync). Anything classified `Conflict` is
  queued and surfaced — auto-sync never auto-merges or auto-overwrites.

### E5.2 — Conflict resolution UI `[L]` (the data-loss-critical piece)
- A conflict list fed by `SyncResult.Conflict`. Per entry, offer: **keep mine**,
  **keep theirs**, **keep both** (write `name (conflicted copy <device/date>).ext`),
  and for text files a **3-way merge** view (base/mine/theirs).
- Nothing is destructive until the user picks; "keep both" is the safe default and the
  only thing offered for binary/unmergeable files.
- Resolution writes a new agreed state and updates `lastSyncedHash` so the pair
  re-converges. All of this runs through the E5.0 pure core + tests.

### E5.3 — Delta sync for small edits `[M]`
- Today every sync zips and round-trips. When only a few small files are dirty
  (detectable purely from `contentHash != lastSyncedHash` in the index), upload just
  those files instead of a full archive. Hashes are already tracked, so this is an
  optimization layered on E5.0's classification, not a new source of truth.
- Keep the full-zip path as the fallback / first-sync path.

### E5.4 — Pluggable backends `[L]`
- `IRemoteSyncRepository` is already the seam. Tighten it to be transport-agnostic
  (no custom-server assumptions leaking) and add adapters: local-folder, WebDAV, S3.
- A `SyncBackend` selection in workspace settings; the custom server becomes one impl.
- Pure-core (E5.0) stays backend-agnostic; only the transport differs.

### E5.5 — Conflict-safe app-DB sync `[L, research]`
- The DB-as-blob is the worst case: a `Conflict` on `sqlite.db` means one side's rows
  silently vanish. Options to evaluate:
  1. **Per-record export** — serialize collections/rows/tags to per-entity files (e.g.
     JSONL keyed by id) that sync as ordinary files, so row-level 3-way + keep-both
     applies. DB becomes a local cache rebuilt from these.
  2. **CRDT / oplog** — append-only operation log per device, merged deterministically;
     `updatedTime`/`id` already exist on the DTOs to seed last-writer-wins-per-field.
  3. **Field-level last-write-wins** with tombstones for deletes.
- Deliver as a written design + spike before any migration; gate behind a backup
  (copy `sqlite.db` → `sqlite.db.bak` before the first v2 DB sync).

## 4. Cross-cutting guardrails
- **Always back up before destructive convergence** (conflicted-copy or `.bak`).
- **Auto-sync is conflict-averse**: it only does provably-safe one-sided actions.
- **The pure core is the contract**: every classification/merge decision lives in a
  pure function with exhaustive tests; the I/O layer only executes decisions.
- **Feature-flag the rollout**: E5.0 ships behind a flag mapping `Conflict`→legacy
  behavior, so we can land the refactor + tests with zero behavior change, then flip
  conflict handling on once E5.2 exists.

## 5. Suggested order
`E5.0 (refactor+tests)` → `E5.1 (auto-sync, safe-only)` → `E5.2 (conflict UI)` →
`E5.3 (delta)` → `E5.4 (backends)` → `E5.5 (DB, research)`.
