# Informational help assistant

The assistant is a public, read-only guide to ParcelTracker. It explains registration,
login, saved pickup addresses, sending parcels, parcel fields, statuses and navigating
the shipment list. It does not retrieve account/shipment records or perform actions.

## What the AI actually does

This is a constrained topic-selection assistant, not a general chatbot. `HelpTopic`
contains the reviewed Hungarian/English answers and allowed internal links. The
backend normalizes a question and extracts ranked topic IDs using its keyword list.
Only these canonical IDs are sent to Gemini. The full question, names, email addresses,
tracking numbers, browser session ID, application database data and conversation
history are never included in the provider request. Questions are neither persisted
nor logged by the assistant implementation. Normal application/infrastructure logs
still need their own operational configuration.

Gemini may select one of the proposed topic IDs in a JSON response. The backend checks
the selection against that exact allowlist, then returns its own reviewed answer and
links. No model-generated text, HTML, external URL or action reaches the user. The
model has no tools and the assistant has no repositories or access to other business
services. The cost of this strict privacy boundary is limited understanding of novel
phrasing; unrecognized questions receive the general help answer and FAQ/contact links.
Improve the curated keyword list and help content when adding features.

If Gemini is disabled, unconfigured, unavailable, blocked, rate limited, interrupted
or returns an invalid response, the same catalogue supplies a deterministic FAQ answer.
The interface labels FAQ and AI-selected help separately. There is no fake AI success
when a key is absent. Each question is independent; previous answers are not used as
conversation context.

## Free-tier setup

1. Open https://aistudio.google.com/api-keys with your Google account.
2. Create a key for a project on the **Free** tier. Do not link a billing account or
   upgrade the project to a paid tier if free-only usage is required. Availability,
   verification requirements and provider quotas depend on your project/account.
3. Set `GEMINI_API_KEY` in the **backend** run configuration (IntelliJ: Run → Edit
   Configurations → Environment variables) or in deployment secrets. Restart the backend.
4. Open Help, ask about a supported topic, and confirm the answer is labelled AI help.
   Without a key, Help still works and reports FAQ-based help.

Do not put the key in Angular, source control, screenshots or chat. `AI_ASSISTANT_ENABLED=false`
disables provider calls explicitly. No dependency, database migration or paid provider
fallback is required. The implementation uses the still-supported `generateContent`
REST endpoint for `gemini-3.5-flash-lite`, with structured JSON output and an 8-second
request timeout. It sends the key in a header to a fixed HTTPS endpoint; redirects are
not followed. Model availability and free-tier terms can change, so verify them in
AI Studio before enabling. Configuring a key from a paid project can incur charges;
the application cannot inspect or enforce the Google billing tier.

By default a single process permits at most **30 AI attempts per UTC day**, **five
per browser session per day**, and **one in-flight provider request**. Failed attempts
consume the budget and pause provider requests for 15 minutes. Remaining questions
use FAQ help. The bounded in-memory budget resets on restart and applies per process;
use shared durable quotas if deploying multiple instances or requiring a strict
cross-restart spending bound. These limits are additional application safeguards,
not a claim about Google's free allowance. There is no automatic model upgrade,
payment activation or retry to an alternative provider.

Official references checked during implementation:

- https://ai.google.dev/gemini-api/docs/pricing
- https://ai.google.dev/gemini-api/docs/structured-output
- https://ai.google.dev/gemini-api/docs/text-generation
- https://aistudio.google.com/docs/interactions-overview (generateContent remains supported)

## API and UI

`POST /api/assistant` accepts only `{ "question": "...", "language": "HU" }` or EN.
The question must be nonblank and at most 400 characters. It is available without
login but retains the existing session-backed CSRF protection. Angular obtains a fresh
masked CSRF token before POST. Responses use `Cache-Control: no-store` and contain
only `answer`, `source` (AI or FAQ) and labelled internal `links`.

The floating modeless help panel supports HU/EN, existing light/dark themes, small
screens, keyboard focus, Escape and navigation through RouterLink. It prevents double
submits, bounds question length, cancels requests on closing/destroy/language change
and renders answers through Angular text interpolation. Network errors offer a direct
local FAQ link. No chat history is written to local storage.

## Validation and release

Tests cover topic matching and accent normalization, real form submission, CSRF,
anonymous access, input validation, provider payload/response parsing, invalid or
injected output, budgets/cooldown/day rollover, interruption, fallback, safe text
rendering, cancellation and language changes. Provider tests use a mocked HTTP client
and never call a paid or live API. Actual Gemini acceptance still requires your own
free-tier API key and a smoke test.

This branch builds on the footer work in PR #8, whose contact/FAQ pages are used as
fallback destinations. Merge that prerequisite first (or merge this branch including
it). The help answers deliberately describe only already implemented flows; they do
not promise real courier service, delivery predictions, password-reset functionality
or verified contact-mailbox ownership.
