# NearBy — Android Client (Public Version)

> **This is the public, sanitized version of the NearBy Android app.**
> It was published from a private repository as a single clean commit. Earlier history, internal design notes and all credentials were removed, and sensitive defaults were replaced with `PLACE_HOLDER`.

> ⚠️ **The app is deactivated on Google Play.** NearBy is no longer available in the store, and its companion backend is offline. You can read, study and build this code, but the app cannot talk to a live server out of the box.

---

## What is NearBy?

NearBy is a **decision app** for places: it helps you find a place, get a recommendation with a clear reason behind it, and plan a trip. Every card is meant to answer *"why this place?"*, not just list results.

It has three pillars:

- **Assistant**: a chat-style assistant. You ask in natural language, it streams back structured results (place picks, hotels, events, flights, transit directions, trip plans) rendered as native cards rather than plain text.
- **Discover**: browse places around you on a map, with categories, details, photos and collections.
- **Travel**: plan multi-day trips, view each day on a map (including a photorealistic 3D view), track a budget and get a recap.

It also includes **Roam**, an opt-in passive discovery mode that notices interesting places as you move around. It uses a foreground location service and asks for explicit consent.

## Screenshots

> Captured from the app while it was live. The UI shown is in Turkish; the app supports 8 languages.

### Demo

<table>
  <tr>
    <td align="center"><img src="screenshots/demo-transit.gif" width="240" alt="Transit directions demo"/><br/><sub>Asking for public transit directions</sub></td>
    <td align="center"><img src="screenshots/demo-trip-3d.gif" width="240" alt="Trip plan 3D demo"/><br/><sub>Exploring a trip day in photorealistic 3D</sub></td>
  </tr>
</table>

### Assistant

<table>
  <tr>
    <td align="center"><img src="screenshots/assistant-welcome.jpg" width="200" alt="Assistant welcome"/><br/><sub>Welcome & quick prompts</sub></td>
    <td align="center"><img src="screenshots/assistant-activity.jpg" width="200" alt="Assistant activity trace"/><br/><sub>Live activity trace while tools run</sub></td>
    <td align="center"><img src="screenshots/assistant-results-ankara.jpg" width="200" alt="Place results"/><br/><sub>Grounded place picks</sub></td>
    <td align="center"><img src="screenshots/assistant-transit.jpg" width="200" alt="Transit card"/><br/><sub>Transit directions card</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/assistant-map-ankara.jpg" width="200" alt="Map with results"/><br/><sub>Results on the map</sub></td>
    <td align="center"><img src="screenshots/assistant-map-kadikoy.jpg" width="200" alt="Map with categories"/><br/><sub>Category search on the map</sub></td>
    <td align="center"><img src="screenshots/travel-guide-istanbul.jpg" width="200" alt="Travel guide"/><br/><sub>Travel guide with a reason for every place</sub></td>
    <td align="center"><img src="screenshots/profile.jpg" width="200" alt="Profile"/><br/><sub>Profile & collections</sub></td>
  </tr>
</table>

### Discover, Travel & Roam

<table>
  <tr>
    <td align="center"><img src="screenshots/discover-roam.jpg" width="200" alt="Roam mode card"/><br/><sub>Discovery modes: Roam</sub></td>
    <td align="center"><img src="screenshots/discover-save-reminder.jpg" width="200" alt="Save reminder card"/><br/><sub>Discovery modes: Save reminder</sub></td>
    <td align="center"><img src="screenshots/discover-group-trips.jpg" width="200" alt="Group trips card"/><br/><sub>Discovery modes: Group trips</sub></td>
    <td align="center"><img src="screenshots/travel-trips.jpg" width="200" alt="Trips"/><br/><sub>Upcoming trip & saved plans</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/roam-settings.jpg" width="200" alt="Roam settings"/><br/><sub>Roam setup: radius & duration</sub></td>
    <td align="center"><img src="screenshots/roam-notification.jpg" width="200" alt="Roam notifications"/><br/><sub>Roam discoveries as notifications</sub></td>
    <td></td>
    <td></td>
  </tr>
</table>

## Tech stack

| Area | Libraries |
|---|---|
| Language / UI | Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose |
| Architecture | MVVM + unidirectional state (`UiState` / `UiIntent` / `UiEffect`), Hilt DI |
| Networking | Retrofit, OkHttp, Kotlinx Serialization, Server-Sent Events (SSE) for the assistant stream |
| Persistence | Room, DataStore; auth tokens encrypted with an Android Keystore AES-GCM key |
| Maps | Google Maps Compose, Maps 3D, Places SDK, Mapbox (globe view) |
| Location | Play Services Location, foreground service for Roam |
| Firebase | Analytics, Crashlytics, Cloud Messaging |
| Monetization | RevenueCat (subscriptions), Google Mobile Ads |
| Auth | Google Sign-In (Play Services Auth) + guest mode |
| Images / logging | Coil, Timber |

- `minSdk` 26, `targetSdk` / `compileSdk` 36
- Localized into 8 languages: English, Turkish, German, Spanish, French, Italian, Portuguese, Russian

## Project structure

```
app/src/main/java/com/mermela/nearby/
├── core/          # cross-cutting: auth/session, analytics, crash, notifications, roam service, speech, language
├── data/          # API services, DTOs, repositories, Room DB, DataStore, assistant SSE client + parser
├── di/            # Hilt modules (network, database, repositories, analytics, …)
├── domain/        # models, mappers, use cases, conversation state/reducer
├── ui/
│   ├── components/  # shared Compose components
│   ├── navigation/  # nav graph + session gate
│   ├── screens/     # feature screens (chat, discover, travel, roam, placedetail, paywall, profile, …)
│   │   └── chat/cards/  # one Compose component per assistant card type
│   └── theme/       # colors, typography, shapes
└── util/
```

### Assistant streaming

The assistant endpoint answers as an SSE stream. `AssistantSseClient` opens the stream, `AssistantSseParser` turns raw events into the typed events in `AssistantEvent.kt`, and `ConversationReducer` folds them into the conversation state. Each card type the server can send (`curated_picks`, `hotels_carousel`, `events_carousel`, `flights_carousel`, `trip_plan`, `transit_directions`, …) maps to a component in `ui/screens/chat/cards/`, dispatched by `MessageList.kt`.

## Building it yourself

The repository builds only once you supply your own keys and Firebase config, none of which are included.

### 1. Requirements

- Android Studio (recent stable) with JDK 17+
- Android SDK 36

### 2. `local.properties`

Create `local.properties` in the project root (it is git-ignored):

```properties
sdk.dir=/path/to/Android/sdk

# Backend: the original server is offline, point this at your own implementation
API_BASE_URL=https://your-backend.example.com/v1/

# Google Maps / Places / Maps 3D
MAPS_API_KEY=your_google_maps_key

# Mapbox (runtime token)
MAPBOX_ACCESS_TOKEN=pk.your_mapbox_public_token

# RevenueCat public SDK keys
REVENUECAT_API_KEY_DEBUG=your_revenuecat_test_key
REVENUECAT_API_KEY_RELEASE=your_revenuecat_google_key

# Optional: only for local HTTP backends
USES_CLEARTEXT_TRAFFIC=false

# Optional: release signing
RELEASE_KEYSTORE_PATH=/path/to/keystore.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

Without these values the build falls back to `PLACE_HOLDER`, which compiles but cannot reach any real service.

### 3. Mapbox downloads token

The Mapbox SDK is pulled from Mapbox's authenticated Maven repository. Add a secret downloads token to `~/.gradle/gradle.properties`:

```properties
MAPBOX_DOWNLOADS_TOKEN=sk.your_mapbox_downloads_token
```

### 4. Firebase

Create a Firebase project for the package `com.mermela.nearby` (or change `applicationId`), download `google-services.json` and place it in `app/`. The Google Services plugin needs this file for the build.

### 5. Build

```bash
./gradlew assembleDebug
```

## Backend architecture

The companion backend is **not** part of this repository and is no longer running. This section explains how it worked, so the client code makes sense. To run the app end to end you need to provide a compatible server at `API_BASE_URL`. The request/response contracts can be read from the Retrofit interfaces and DTOs under `data/`.

### Overview

```
┌──────────────────────────┐
│  Android app (Compose)   │  location · local time · language
└────────────┬─────────────┘
             │  POST /v2/assistant/chat   (JWT)  →  SSE response
             ▼
┌───────────────────────────────────────────────────────────────┐
│  Ktor server (Netty, JVM 17)                                  │
│                                                               │
│  Routes ─► ConversationLoop ─► LLM (Claude Haiku, tool use)   │
│                 │                                             │
│                 ▼                                             │
│            ToolRegistry  (~30 tools)                          │
│     ┌───────────┼─────────────┬──────────────┐                │
│     ▼           ▼             ▼              ▼                │
│ PlaceLedger  GroundingLedger  PlaceRanker   Trip planner      │
│ (no unknown  (no claim        (distance /   (clustering,      │
│  places)      without source)  rating /      routing, hero    │
│                                popularity)   selection)       │
│                                                               │
│  PostgreSQL + PostGIS (Exposed, Flyway) · Caffeine / Redis    │
└───────────────┬───────────────────────────────────────────────┘
                │  external data
                ▼
   place search · reviews · web pages · flights · hotels · events
   routing · transit · weather · Wikipedia · OpenStreetMap
```

### Stack

| Area | Technology |
|---|---|
| Server | Kotlin 2.1, Ktor 3 (Netty), shipped as a fat JAR |
| Database | PostgreSQL with PostGIS, Exposed ORM, Flyway migrations, HikariCP |
| Cache | Caffeine (in-memory) + optional Redis, falling back to a Postgres cache table |
| Auth | JWT access + refresh tokens, Google sign-in, guest accounts |
| LLM | Anthropic Claude Haiku 4.5 for the tool-using assistant; Gemini Flash models for plain-text generation and trip normalization/curation, with automatic fallback to Claude |
| Push | Firebase Admin SDK (FCM) |
| Observability | Micrometer + Prometheus, Logback |
| Payments | RevenueCat webhooks for subscription state |

### API surface

| Path | Purpose |
|---|---|
| `/v2/assistant/chat` | Main assistant turn, streamed as SSE |
| `/v2/assistant/trip-intent/*` | Trip wizard / form submission → full trip plan |
| `/v2/assistant/trips/*` | Saved trips, days, budget, recap |
| `/v2/assistant/profile`, `/chips`, `/discoveries`, `/airports` | Profile, suggestion chips, saved discoveries, airport lookup |
| `/v2/places/*` | Place detail (cached, source-grounded narrative) |
| `/v2/discover/*`, `/v2/recommendations/*` | Discover feed and recommendations |
| `/v2/roam/*` | Roam consent, location pings, discovery notifications |
| `/v2/dialog` | Remotely configured in-app dialogs (rate / feedback) |
| `/v1/*` | Legacy endpoints, frozen for older app versions |

### How an assistant turn works

1. **Request.** The client sends the user message with a small world state: coordinates, local timestamp, city name and UI language. Non-text actions (selecting a pin, opening a notification, session start) are sent as `clientEvent`s on the same endpoint.
2. **Context.** The server loads up to the last 20 turns of the conversation, the user's long-term profile (diet, budget, transport preference, home city, preferred form of address, …) and saved places, and renders them into the system prompt. Stable parts of the prompt use prompt caching.
3. **Tool-use loop.** There is no separate intent classifier. Claude reads the message and decides which tools to call, for up to 6 iterations per turn. Tools fall into groups:
   - **Context**: `get_world_state`, `update_user_profile`
   - **Search**: `search_places`, `find_similar_places`, `search_pharmacy_on_duty`
   - **Presentation**: `present_places`, `present_curated_picks`, `ask_clarify`, `suggest_followups`
   - **Enrichment**: `get_place_reviews`, `get_wikipedia_summary`, `web_research`, `explain_place`, `recall_saved_places`
   - **Travel**: `plan_trip`, `plan_day`, `search_flights`, `search_hotels`, `get_events`, `recommend_accommodation_zone`, `present_travel_guide`
   - **Routing**: `get_route`, `get_transit_route`, `optimize_trip_stops`, `get_reachable_area`, `get_weather`
4. **Streaming.** While tools run, the server emits progress events (`tool_invoked`, `tool_completed`). Tools emit `card_block` and `map_update` events directly, so cards and map pins show up before the final text. Only the last iteration's text is streamed as `text_block` deltas. The turn ends with `turn_completed`, which includes token usage and cost.

### Grounding: no hallucinated places

NearBy is designed as a *decision* app, so every recommendation has to be real and justified:

- **PlaceLedger.** Every place returned by a real data source during the turn is recorded. Anything the model tries to present (`present_places`, `plan_trip`, …) is resolved against this ledger. Names that never came from a source are silently dropped and logged, and the model is told how many were dropped.
- **GroundingLedger.** A "why this place" rationale or a caveat is only kept if a matching evidence source (reviews, Wikipedia, web page, description) was actually fetched. No source, no claim.
- **Ranking.** Candidates near a location anchor are scored deterministically: `0.45 · proximity + 0.35 · rating quality + 0.20 · popularity`, where proximity decays with a ~600 m half-life and popularity saturates around 1,000 reviews. The model then picks a small, justified subset, usually no more than five.

### Trip planning

There are two paths:

- **In chat:** the model searches for each theme in the same turn, then calls `plan_trip` with places from the ledger. The server removes geographic outliers (median-based clustering), picks a "hero" stop per day, computes legs between stops and emits a `trip_plan` card.
- **Wizard / form:** `/v2/assistant/trip-intent/submit` runs a pipeline. It geocodes the destination, researches it with web search and travel pages, drafts a day-by-day skeleton with an LLM (strict JSON), then resolves every intended stop to a real place with a geographic gate. Thin days are backfilled. The result is saved, so a trip can be revisited, budgeted and recapped later.

### Data and caching

- **Places** come from a web-search maps provider, with an OpenStreetMap-based provider as fallback. A curated OSM ingest pipeline also feeds a local places pool.
- **Flights and hotels** use a primary provider with a secondary fallback. Events, transit directions, routing / isochrones, weather (Open-Meteo) and Wikipedia each come from a dedicated source.
- **Caching** is two-layered (Redis or Postgres) with stale-while-revalidate and stampede locks. Assistant searches can optionally be cached on an S2 geo-cell grid (behind a flag). Destination geocodes are cached for 30 days.
- **Cost control.** Every upstream call is counted per provider. Retries apply only to 5xx errors (4xx fails fast to avoid wasting paid credits). Paid sources are used only where no cheaper source can do the job.

### Background work

- **Roam.** A worker turns opt-in location pings into nearby-discovery push notifications. Pings expire after 24 hours, and the route itself is stored only on the device, never on the server.
- **Scheduled cleanup jobs** expire Roam sessions and pings, refresh tokens and stale cache entries.
- **Server-side localization.** User-facing data is returned in a structured form, and the client renders it in one of 8 languages.

## Security & Privacy

### Client (this repository)

- **No secrets in source.** API keys, the Mapbox token, RevenueCat keys, AdMob IDs and signing credentials are injected at build time from `local.properties` / Gradle properties. The committed defaults are `PLACE_HOLDER`, and `google-services.json` and keystores are git-ignored.
- **Encrypted token storage.** Access and refresh tokens are encrypted with AES-GCM, using a key generated inside the **Android Keystore**, so the key never leaves secure hardware and is never written to disk.
- **No token backup.** The auth DataStore is excluded from cloud backup and device-to-device transfer (`backup_rules.xml`, `data_extraction_rules.xml`), so tokens can't be restored onto another device.
- **Automatic token refresh.** An OkHttp `Authenticator` refreshes expired access tokens once and serializes concurrent refreshes, so parallel requests don't race to rotate the same refresh token.
- **HTTPS only.** Cleartext traffic is disabled by default (`USES_CLEARTEXT_TRAFFIC=false`) and can only be enabled for a local development backend.
- **Minimal logging.** HTTP logging is enabled only in debug builds, at header level. Release builds log no request data, and the FCM token is truncated before it is logged.
- **Small attack surface.** The only exported component is the launcher activity. Services are not exported, and release builds are minified and obfuscated with R8.
- **Consent-first location.** Location is requested with an in-app explanation first. Roam (background discovery) runs only after explicit, versioned consent, shows an ongoing notification with a timer, and stores the route **only on the device**.
- **Guest mode.** The app can be used without an account. Sign-in is requested only for features that need it.

### Server (not included)

**Authentication**
- Google sign-in ID tokens are verified on the server, never trusted from the client.
- JWT access tokens expire after 15 minutes; refresh tokens last 30 days and are stored as hashes. Refresh tokens **rotate** on every use (the old one is revoked), and "sign out everywhere" revokes all of a user's tokens.
- Guest sessions are scoped to the device.

**Authorization**
- Every user-owned resource (conversations, trips, saved places, profile) is loaded with an ownership check. Requesting someone else's ID returns nothing.
- Premium status is enforced on the server. The client-side subscription flag only affects UI.
- The RevenueCat webhook **fails closed**: if its secret is not configured, every call is rejected. The `Authorization` header is compared in constant time to resist timing attacks.

**Rate limiting & quotas**
- A sliding-window rate limiter (Redis sorted sets, or in memory) keys requests by user ID, falling back to IP for unauthenticated calls. Every response carries `X-RateLimit-Limit`, `X-RateLimit-Remaining` and `X-RateLimit-Reset` headers.
- The default limit is 100 requests/minute, with tighter per-endpoint limits:

  | Endpoint | Limit / min |
  |---|---|
  | Google sign-in, guest session | 10 |
  | Token refresh | 20 |
  | Assistant chat | 30 |
  | Trip wizard submit | 12 |
  | Flight & hotel search | 20 |
  | Place detail | 40 |
  | Read endpoints (lists, get) | 120 |
  | "Viewed" / "visited" markers | 240 |

- **Daily usage quotas** per action for free users protect paid upstream APIs. Premium users are exempt, and the client is told which limits were reached so it can show the paywall instead of failing.

**Hardening**
- CORS is restricted to an explicit host allow-list, and the server refuses to start in production without one.
- Unexpected errors return a generic message with a request ID. Stack traces and internal details are only included outside production.
- Upstream calls retry only on 5xx errors. 4xx errors fail fast so paid credits aren't wasted, and spending is tracked per provider.

**Privacy**
- **Roam data minimization:** location pings are deleted after 24 hours by a scheduled job, and the route itself never leaves the device.
- **No hallucinated facts:** places and "why this place" claims must come from a real data source fetched in the same turn (see *Grounding* above).
- **Account deletion:** users can delete their account and its data from the app.
- Expired refresh tokens and stale cache entries are purged automatically.

## Status

- Not maintained as a live product
- Removed from Google Play (deactivated)
- Backend offline
- Shared for reference and portfolio purposes

## Author

**Mert Melih Aytemur**

## License

Released under the [MIT License](LICENSE).
