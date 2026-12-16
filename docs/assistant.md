# Informational help assistant

The assistant is a public, read-only guide to ParcelTracker. It explains registration,
login, saved pickup addresses, sending parcels, parcel fields, statuses and navigating
the shipment list. It does not retrieve account/shipment records or perform actions.

## Conversation and privacy boundary

With a configured Gemini key, every valid question is sent to the model, including
questions without known keywords, greetings, thanks and follow-ups. Gemini receives
the actual question, up to six previous user/assistant messages, the selected language
and a public application guide built from `HelpTopic`. It generates a natural answer
in its own words. Keyword matching is used only when AI is unavailable.

This changes the original implementation: user-written conversation text **is now sent
to Google Gemini**. The UI discloses this next to the question field and asks visitors
not to enter personal data. No account/shipment records, session identifiers or other
business-service data are added to the prompt. Conversation is held only in browser
memory; New conversation, a language change or page reload clears it. Questions and
provider response details are not logged or persisted by this feature.

The model is instructed to stay within ParcelTracker guidance, clarify ambiguous
questions and avoid claiming to perform actions or know real parcel statuses. These
instructions guide its answers, but cannot guarantee factual accuracy. There are no
tools, database repositories or business-operation calls in the AI implementation.

The provider must return structured JSON: a plain-text `answer` and up to two `topics`.
The server validates shape, string types and length, rejects HTML/embedded URLs and
unknown topic IDs, and maps the IDs to fixed internal routes and translated labels.
The model cannot supply an arbitrary navigation link. Angular renders answers as text,
not HTML. Previous conversation messages can only have USER/ASSISTANT roles and must
form alternating pairs; SYSTEM messages and oversized histories are rejected.

Missing credentials, quota limits and provider failures have distinct, visible fallback
notices. The answer is labelled basic FAQ help rather than AI. Greetings and thanks
also work without a key, while free-form generated conversation requires one.

## Free-tier setup

1. Open https://aistudio.google.com/api-keys with your Google account.
2. Create a key for a project on the **Free** tier. Do not link a billing account or
   upgrade the project to a paid tier if free-only usage is required. Availability,
   verification requirements and provider quotas depend on your project/account.
3. Set `GEMINI_API_KEY` in the **backend** run configuration (IntelliJ: Run → Edit
   Configurations → Environment variables) or in deployment secrets. Restart the backend.
4. Open Help, say hello, ask a freely phrased application question, and confirm the answer is labelled AI help.
   Without a key, Help still works and reports FAQ-based help.

Do not put the key in Angular, source control, screenshots or chat. `AI_ASSISTANT_ENABLED=false`
disables provider calls explicitly. No dependency, database migration or paid provider
fallback is required. The implementation uses the still-supported `generateContent`
REST endpoint for `gemini-3.5-flash-lite`, with structured JSON answers and an 8-second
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

`POST /api/assistant` accepts `{ "question": "...", "language": "HU", "history": [] }` or EN.
History is optional for backwards compatibility, limited to six messages of at most
1600 characters each, and must contain alternating USER/ASSISTANT pairs.
The question must be nonblank and at most 400 characters. It is available without
login but retains the existing session-backed CSRF protection. Angular obtains a fresh
masked CSRF token before POST. Responses use `Cache-Control: no-store` and contain
`answer`, `source` (AI or FAQ), labelled internal `links` and an optional localized
`notice` explaining basic-help mode.

The floating modeless help panel supports HU/EN, existing light/dark themes, small
screens, keyboard focus, Escape and navigation through RouterLink. It prevents double
submits, bounds question length, cancels requests on closing/destroy/language change or New conversation
and renders answers through Angular text interpolation. Network errors offer a direct
local FAQ link. No chat history is written to local storage.

## Validation and release

### Diagnosing provider failures

On a provider failure the backend writes one safe warning starting with
`Gemini request failed:`. It includes a fixed category and, for provider responses,
the HTTP status. It never logs the question, conversation, API key, upstream body,
exception message or stack trace. Parser exceptions are discarded because they may
include fragments of the provider response. The visitor still receives the normal
FAQ fallback notice, without server diagnostics.

`HTTP_ERROR` preserves Google's status: 400 means the request was rejected,
401/403 indicate authentication/access issues, 404 an unavailable endpoint/resource,
429 a provider limit, and 5xx a provider failure. A status alone does not establish
the exact account or configuration problem. `TIMEOUT` and `NETWORK` distinguish
transport failures. `TOKEN_LIMIT`, `BLOCKED_RESPONSE`, `INCOMPLETE_RESPONSE` and
`INVALID_RESPONSE` identify rejected generation/output separately from HTTP errors.

To reproduce after updating this code, restart the backend, send one question and
inspect that warning in its console. A failed call pauses further provider requests
for 15 minutes; requests during that pause do not make a new provider call. Restarting
clears the in-memory cooldown but does not restore Google's quota.

Tests cover generated greetings, free-text questions and follow-ups, conversation
serialization/reset, fallback mode notices, real form submission, CSRF,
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
