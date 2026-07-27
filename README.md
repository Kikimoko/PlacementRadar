# PlacementRadar

AI-powered placement email intelligence and calendar assistant. Filters your Gmail for
genuine placement mail, extracts eligibility criteria/dates/results with a locally-run
LLM, checks your eligibility with an explainable breakdown, flags scheduling conflicts,
and syncs everything to Google Calendar -- without any email content ever leaving your
machine.

## Why this exists

Placement season means dozens of near-identical emails a day. Manually tracking who
you're eligible for, when each OA is, and whether you were shortlisted (vs. a generic
template email) doesn't scale. This automates the triage and adds a layer of trust the
existing tools in this space don't have: confidence-scored extraction, per-criterion
explainable eligibility, and cross-company conflict detection.

## Architecture

```
Gmail inbox
    -> LLM classifier         (is this placement mail?)
    -> LLM extractor          (confidence-scored fields; low-confidence -> user confirms)
    -> Eligibility engine      (explainable, per-criterion pass/fail)
    -> Conflict detector       (OA clashes, exclusivity rules, deadline overlaps)
    -> MongoDB store           (status + full history + audit log)
    -> Calendar sync / Notifications
```

## Stack

- Java 21, Spring Boot 4.1, Spring Security (OAuth2 + JWT), Spring Data MongoDB
- Ollama running Qwen3.6 locally for classification/extraction (no cloud LLM calls)
- Gmail API + Google Calendar API
- MongoDB for application + audit history
- Docker / docker-compose for local dev

## Running locally

```bash
docker compose up -d
docker exec -it <ollama_container_name> ollama pull qwen3.6:8b
```

Then set `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` (from a Google Cloud OAuth2 client
with Gmail + Calendar scopes enabled) as environment variables before starting `app`.

## What's stubbed vs. wired

This scaffold wires the full pipeline logic (classification, extraction, eligibility,
conflict detection, storage, calendar sync) end-to-end in code. Two things need your
own credentials to fully run:

1. **Google OAuth2 client id/secret** -- create one in Google Cloud Console with Gmail
   readonly + Calendar scopes.
2. **Per-user Gmail/Calendar client construction** from the stored refresh token --
   `GoogleApiClientFactory` is referenced but left as a TODO in `EmailPollScheduler`
   and `CalendarSyncService`, since the exact credential storage approach (encrypted
   at rest) is worth deciding deliberately rather than scaffolding blindly.

## Security notes

- All PII (registration number, phone) is hashed via `HashingService` before storage --
  never stored or sent to the LLM in raw form.
- JWT is stateless; sessions aren't stored server-side.
- Every calendar action and stage change is appended to `EmailRecord.auditLog`, enabling
  the undo feature described in the project write-up.
