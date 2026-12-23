# Decisions

<!--
Architecture decisions specific to this project.
Append entries with: mobiai brain save decision
Each entry should record: title, status (active|deprecated), platform,
area, date, decision, reason, files.
-->

## ViewModels may use repositories; Compose screens may not

- id: viewmodels-may-use-repositories
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-07-22

### Decision
Compose screens never access repositories directly; ViewModels may use domain repository interfaces (and Use Cases when present).

### Reason
Matches how the app already works (Home/AppStart/Profile ViewModels inject repos) and keeps Composables free of data-layer dependencies without forcing a Use Case for every screen.

### Alternatives considered
- UI never accesses repositories (including forbidding ViewModel → repo) — rejected; too strict vs current code and unwanted by the team
- Compose screens may inject repositories directly — rejected; blurs presentation boundaries

### Files
- AGENTS.md
- .mobiai/brain/config.json

## Offline-first habit sync dual-write + LWW

- id: offline-first-habit-sync-dual-write-lww
- type: architecture_decision
- status: deprecated
- platform: android
- area: sync_persistence
- date: 2026-07-23

### Decision
~~Habit sync uses offline-first dual-write…~~ **Deprecated 2026-07-23** — replaced by online-first (see below). Offline mutations risked being stranded or confusing vs pull; product chose to require network for all writes.

### Reason
(Original) UI already reads Room offline…

### Alternatives considered
(Original alternatives)

### Files
- spec.md
- app/src/main/java/com/marta/habittracker/data/repository/HabitRepositoryImpl.kt

## Online-first habit sync (read cache offline)

- id: online-first-habit-sync-read-cache
- type: architecture_decision
- status: active
- platform: android
- area: sync_persistence
- date: 2026-07-23

### Decision
Habit mutations (create, update, toggle complete, delete) require internet. Order: connectivity check → Supabase write → Room cache update. Without network, show a user-facing "no internet" error and do not change Room. Reads use Room cache and work offline. Pull on authenticated login/app start refreshes Room from Supabase (remote is source of truth). Same client UUID PK in Room and Supabase.

### Reason
Avoids lost/overwritten offline edit queues without building an outbox. Still allows browsing cached habits without connectivity.

### Alternatives considered
- Offline-first dual-write + LWW — rejected; pending local changes vs pull was confusing and needed push-after-merge
- Outbox + worker — more correct offline writes, deferred as unnecessary if writes require network
- Block reads offline too — rejected; user wants cached read-only offline

### Files
- spec.md
- docs/plans/2026-07-23-habit-sync-supabase.md
- app/src/main/java/com/marta/habittracker/data/repository/HabitRepositoryImpl.kt

## Friends tab MVP is UI-only empty state

- id: friends-tab-mvp-is-ui-only-empty-state-20260730-124350
- type: architecture_decision
- status: active
- platform: android
- area: friends_ui
- date: 2026-07-30

### Decision
Friends tab MVP is UI-only empty state: Figma Make header (title + compact gradient Add button with no-op click) and centered empty copy. No ViewModel, repository, Supabase, friend list, challenges, or bottom sheets.

### Reason
Product chose empty-state-first before social backend.

### Alternatives considered
- Full Figma friends list + sheets with mock data — deferred
- Pure centered empty without header Add — rejected
- Add bottom sheet UI without backend — deferred

## Friends social schema: profiles friendships challenges is_public

- id: friends-social-schema-profiles-friendships-challenges-is-pub-20260731-105933
- type: architecture_decision
- status: active
- platform: android
- area: supabase_social
- date: 2026-07-31

### Decision
Full Figma Friends backend on Supabase: profiles + friendships (request/accept) + habits.is_public + challenges with two habit FKs (same semantic habit). Progress computed from habit_records between starts_at/ends_at. RLS: owner CRUD; accepted friends SELECT public habits; challenge participants read peer records for progress.

### Reason
Matches Figma (friends list, public habits, active challenges, add-friend requests) without denormalized progress columns.

### Alternatives considered
- Instant friendship / follow — rejected
- Profile-level privacy only — rejected (per-habit)
- Stored progress columns — rejected (computed)
- Separate friend_requests table — deferred; single friendships.status is enough

## Glance home widgets: habit challenge weekly (Approach A)

- id: glance-widgets-habit-challenge-weekly-20260807
- type: architecture_decision
- status: active
- platform: android
- area: widgets_glance
- date: 2026-08-07

### Decision
Three Jetpack Glance widgets: (1) configurable personal habit with online-first complete toggle + Room reads; (2) configurable challenge view-only with challengeId + local snapshot (no Room for challenges); (3) weekly summary view-only from Room. Configuration via App Widget config activity on add. Updates on habit toggle, app foreground, and periodic 30–60 min refresh.

### Reason
Matches product choices (complete on habit widget only; challenge/week read-only; classic picker on add; online-first mutations). Snapshot needed because social challenges are remote-only in MVP.

### Alternatives considered
- Network-only refresh for all widgets — rejected; fragile offline
- Single multipage widget — rejected; worse UX
- Offline Room mutations from widget — rejected; breaks online-first sync
- Configure from Profile/Detail — rejected; config-on-add only for MVP

### Files
- spec.md

## Password reset via custom-scheme deep link (no web page)

- id: password-reset-deeplink
- type: architecture_decision
- status: active
- platform: android
- area: auth
- date: 2026-08-10

### Decision
Password reset uses Supabase `resetPasswordForEmail` with `redirectTo = habittracker://auth/reset`. Opening the email deep link imports the recovery session in-app (`handleDeeplinks`); user sets a new password on a dedicated Reset screen; then sign out and return to Login. Forgot password is a dedicated screen (not a dialog). No intermediate web page; no App Links for MVP.

### Reason
Matches product choice (in-app only), reuses existing Auth/Clean Architecture patterns, and keeps security messaging generic (no email enumeration). Sign-out after update avoids leaving a recovery session logged in.

### Alternatives considered
- Email + Supabase-hosted web reset page — rejected; user wants deep link to app
- Android App Links (https) — deferred; custom scheme is faster MVP
- Stay logged in / navigate Home after reset — rejected; prefer Login for clarity/security
- Forgot as dialog on Login — rejected; dedicated screen clearer for errors/copy

### Files
- spec.md
- docs/plans/2026-08-10-password-reset-deeplink.md
- app/src/main/java/com/marta/habittracker/di/SupabaseModule.kt
- app/src/main/java/com/marta/habittracker/data/repository/AuthRepositoryImpl.kt
- app/src/main/java/com/marta/habittracker/presentation/screens/auth/

## Client IDs use UUIDv7 via kotlin.uuid

- id: client-ids-uuidv7-kotlin-uuid-20260811
- type: architecture_decision
- status: active
- platform: android
- area: identifiers
- date: 2026-08-11

### Decision
All new client-generated IDs (habits, habit_records, friendships, challenges, mapper fallbacks) use UUIDv7 as String via a central helper wrapping kotlin.uuid.Uuid.generateV7(), with OptIn ExperimentalUuidApi. Existing persisted v4 IDs are not migrated. Postgres uuid columns unchanged.

### Reason
Time-ordered IDs improve locality/sorting; Kotlin 2.4.10 already provides generateV7 in stdlib so no new dependency. A single helper prevents accidental UUID.randomUUID() (v4) call sites.

### Alternatives considered
- External UUID library (e.g. uuid-creator) — rejected; unnecessary dependency
- Hand-rolled UUIDv7 — rejected; error-prone vs stdlib
- Migrate existing v4 rows — rejected; high risk, no product need

### Files
- spec.md
- app/src/main/java/com/marta/habittracker/core/IdGenerator.kt

## Bloom API authenticated with the Supabase session JWT

- id: bloom-api-authenticated-with-the-supabase-session-jwt-20261114-174321
- type: architecture_decision
- status: active
- platform: android
- area: bloom_api_auth
- date: 2026-11-14

### Decision
The Bloom AI API (AWS Lambda, Function URL) requires `Authorization: Bearer <Supabase access token>` on `/api/chat` and validates it against the project JWKS (ES256, iss `<SUPABASE_URL>/auth/v1`, aud/role `authenticated`, not anonymous). The app sends the session token; on 401 it refreshes the session once and retries once, then shows `recommendation_error_session`. AWS cost capped with reserved concurrency (5) and a 5 USD/month budget alert.

### Reason
The API URL ships inside the APK; an open endpoint lets anyone spend the Groq quota. The project already has Supabase auth with asymmetric signing keys, so no new secret is needed in the app or the API.

### Alternatives considered
- Shared static API key in the APK — rejected: extractable by decompiling.
- Play Integrity / Firebase App Check — deferred: more setup than needed now.
- Per-user rate limiting — deferred to a later feature.

### Files
- bloom-api/main.py
- app/src/main/java/com/marta/habittracker/data/remote/ai/datasources/AIDataSource.kt
- app/src/main/java/com/marta/habittracker/data/remote/supabase/SupabaseSession.kt

## Bloom chat actions: model proposes via tool calling, app validates and executes

- id: bloom-chat-actions-model-proposes-via-tool-calling-app-valid-20261115-180600
- type: architecture_decision
- status: active
- platform: android
- area: bloom_chat
- date: 2026-11-15

Chat orders (create habit, mark/unmark a day of the current week) use Groq tool calling (propose_create_habit, propose_set_completion) in bloom-api; the API never writes to Supabase. It returns {message, action?}. The app re-validates with Home rules (shownOn, Monday..today) and the form catalogs, shows a confirmation card, and on confirm saves through SaveHabit / toggleHabitCompletion (online-first). Revalidates on confirm; habit id generated at proposal time to make retries idempotent. History carries action + status so the model knows outcomes. Rejected: structured outputs (Groq does not combine it with tools; strict mode reported unreliable on gpt-oss-120b); server-side writes (would need Supabase secrets in the Lambda); executing without confirmation (product decision).

### Files
- bloom-api/main.py
- app/src/main/java/com/marta/habittracker/domain/usecase/ResolveAssistantAction.kt
- app/src/main/java/com/marta/habittracker/domain/usecase/ExecuteAssistantAction.kt
- ai-docs/features/chat-actions/PLAN.md

## Bloom chat challenges: app resolves the friend, Bloom never sees friends

- id: bloom-chat-challenges-app-resolves-the-friend-bloom-never-se-20261116-095055
- type: architecture_decision
- status: active
- platform: android
- area: bloom_chat
- date: 2026-11-16

Chat challenges reuse the chat-actions pattern (tool propose_create_challenge; app validates and executes). Privacy decision: no friend data is sent to Groq. The tool only carries friend_name as the person typed it; the app matches it locally against accepted friends (display name or username, case/accent-insensitive, exact beats partial, <2 chars = not found). On no match / ambiguous / no friends / lookup failure the app shows its own notice instead of Bloom's text and the turn is sent back as action_status=discarded + discard_reason (never the notice, which may list friend names). Durations limited to 3/7/14/30, rounded in the app (tie -> longer). createChallenge accepts fixed habitId/challengeId; on INSERT failure it checks fetchChallengeById before rolling back the habit, making chat retries idempotent and fixing a lost-response rollback bug in the Friends sheet. Rejected: sending the friends list to Bloom (third-party data to an external LLM).

### Files
- bloom-api/main.py
- app/src/main/java/com/marta/habittracker/domain/usecase/ResolveChallengeProposal.kt
- app/src/main/java/com/marta/habittracker/domain/usecase/MatchChallengeFriend.kt
- app/src/main/java/com/marta/habittracker/data/repository/CreateChallengeSteps.kt
- ai-docs/features/chat-challenges/PLAN.md

## Chat voice input: system panel via ActivityResultContract, no RECORD_AUDIO

- id: chat-voice-input-system-panel-via-activityresultcontract-no-20261130-114812
- type: architecture_decision
- status: active
- platform: android
- area: bloom_chat
- date: 2026-11-30

Dictation opens the system voice panel (ACTION_RECOGNIZE_SPEECH) from the Screen with SpeechInputContract, like the photo picker. The ViewModel appends the text to the draft and never sends it. No RECORD_AUDIO, no queries: opening failures are caught (ActivityNotFoundException, SecurityException). Never log the transcript or the draft. The composer keeps only selection/composition in a TextFieldValue; its text is always the draft, and a separate event channel moves the cursor to the end after a dictation. lastText (remember(draft)) avoids losing two quick edits made before recomposition. Keep the 4 dp gap between mic and send: without it, the 40 dp send button's expanded touch area cut the mic's to 44 dp. Rejected: SpeechRecognizer in the app (microphone permission) and server transcription (audio leaves the phone through Bloom, API changes).

### Files
- app/src/main/java/com/marta/habittracker/presentation/screens/recommendations/SpeechInput.kt
- app/src/main/java/com/marta/habittracker/presentation/screens/recommendations/RecommendationScreen.kt
- ai-docs/features/chat-voice-input/PLAN.md
