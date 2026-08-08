# Collaborative filtering demonstration

Runs the rating and recommendation features end to end against a **real**
backend, so the collaborative filtering engine actually executes rather than
being mocked.

Everything here targets a **throwaway local Postgres database**. Nothing touches
the team's Supabase instance.

---

## What it proves

### `rating-rules.api.spec.js` — who can rate an event

Every fixture breaks exactly one rule at a time, so a pass cannot be a pass for
the wrong reason.

| Rule | Case | Result |
|------|------|--------|
| Role | anonymous / `ORGANIZER` / `ADMIN` / `ATTENDEE` | 401 / 403 / 403 / **201** |
| Profile | `ATTENDEE` who never completed a profile | 404 |
| Event | unknown id · called-off event · not-yet-started event | 404 / 403 / 403 |
| Attendance | no booking · `CANCELLED` booking · `CONFIRMED` booking | 403 / 403 / **201** |
| Uniqueness | same attendee twice · different attendee | 409 / **201** |
| Identity | `attendeeId` forged in the body | ignored — stored against the token's owner |
| Score | 0 · 6 · −3 | 400 |
| Afterwards | owner edits · stranger edits · anonymous reads · admin deletes | 200 / 403 / 200 / 200 |

### `recommendation.api.spec.js` — the algorithm

| # | Step |
|---|------|
| 1 | Four attendees post 20 ratings through `POST /api/v1/ratings` |
| 2 | Averages and star histograms aggregate correctly |
| 3 | Opposite tastes get opposite rankings from the same catalogue |
| 4 | Events you already booked or rated are never suggested back |
| 5 | A brand-new attendee gets popularity fallbacks, clearly labelled |
| 6 | Item-based CF: "attendees who liked this also liked" |
| 7 | A census of which strategies actually fired |

### `recommendation.ui.spec.js` — the same thing in a browser

Signs in, shows the cold-start state, clicks through five star ratings, and
comes back to a personalised page. Then repeats as an attendee with the
opposite taste.

---

## Prerequisites

- Local **PostgreSQL** on `localhost:5432` (user `postgres`, password `root` —
  adjust in the two Java files if yours differs)
- **Redis** on `localhost:6379` (the app autoconfigures a connection even with
  caching off)
- **JDK 25** — the same toolchain Gradle uses. Find it with
  `./gradlew -q javaToolchains`

---

## Running it

### 1 · Create the throwaway database

```bash
PG_JAR=$(find ~/.gradle/caches -name 'postgresql-*.jar' ! -name '*sources*' | head -1)
java -cp "$PG_JAR" demo/CreateDemoDb.java
```

Drops and recreates `eventconnect_demo`, so every run starts clean.

### 2 · Start a second backend against it

```bash
./gradlew bootJar

java -jar build/libs/eventconnect-0.0.1-SNAPSHOT.jar \
  --server.port=8081 \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/eventconnect_demo \
  --spring.datasource.username=postgres \
  --spring.datasource.password=root \
  --spring.cache.type=none \
  --spring.jpa.hibernate.ddl-auto=update
```

Port 8081 leaves your normal instance on 8080 alone. `spring.cache.type=none`
matters for a demonstration: with Redis caching on you would be reading a
memoised answer rather than watching the engine run, and the two instances would
share cache keys.

Hibernate creates the schema, including the new `event_ratings` table.

### 3 · Seed accounts, events and attendance

```bash
PG_JAR=$(find ~/.gradle/caches -name 'postgresql-*.jar' ! -name '*sources*' | head -1)
CRYPTO_JAR=$(find ~/.gradle/caches -name 'spring-security-crypto-*.jar' ! -name '*sources*' | head -1)
CL_JAR=$(find ~/.gradle/caches -name 'commons-logging-1.3*.jar' ! -name '*sources*' | head -1)

cd demo && java -cp "$PG_JAR:$CRYPTO_JAR:$CL_JAR" SeedDemo.java
```

> On Windows use `;` instead of `:` between classpath entries.

This seeds **only the preconditions** — five attendees, nine events, and 21
confirmed bookings. It deliberately seeds **no ratings**: those are posted
through the real REST API by the specs, because the rating flow is half of what
is being demonstrated.

Confirmed bookings have to be seeded directly because the API can only produce
one by completing the whole eSewa payment round trip.

It writes `demo-ids.json`; copy it next to the specs if the ids changed:

```bash
cp demo/demo-ids.json frontend/e2e-demo/demo-ids.json
```

### 4 · Run the demonstration

```bash
cd frontend

npm run demo          # everything
npm run demo:api      # HTTP only, no browser — fastest

# just the eligibility rules:
npx playwright test --config=playwright.demo.config.js --project=api rating-rules
npm run demo:ui       # browser driving the rating and For-you pages
npm run demo:ui:watch # headed, so you can watch it click through
```

To slow the headed run down for an audience, set `SLOW_MO` (milliseconds per
action) first — `SLOW_MO=350 npm run demo:ui:watch` in bash, or
`$env:SLOW_MO=350; npm run demo:ui:watch` in PowerShell.

The `ui` project starts its own Vite server on **5173** with the proxy pointed
at 8081. It has to be 5173 (or 4200) — `CorsConfig` trusts only those origins,
and the browser sends an `Origin` header on the proxied POSTs.

Screenshots land in `frontend/e2e-demo/screenshots/`.

---

## The seeded taste profiles

| Attendee | Tech Summit | AI Workshop | Code Camp | Acoustic Night | Rock Festival |
|----------|-------------|-------------|-----------|----------------|---------------|
| Asha     | 5 | 5 | 4 | 2 | 1 |
| Bikash   | 5 | 4 | 5 | 2 | 2 |
| Chandra  | 1 | 2 | 1 | 5 | 5 |
| Deepa    | 2 | 1 | 2 | 5 | 4 |
| Esha     | — | — | — | — | — |

Asha and Bikash are near-twins; Chandra and Deepa are their mirror image; Esha
attended nothing, which makes her both the eligibility-gate case and the
cold-start case. Because the disagreement is *structured* rather than random,
every neighbourhood the engine finds can be checked by hand.

Three more accounts exist only to fail the rating gate:

| Account | Why it exists |
|---------|---------------|
| `organizer@demo.test` | wrong role — organizers cannot rate |
| `admin@demo.test` | wrong role for writing, but may delete (moderation) |
| `noprofile@demo.test` | right role, no attendee profile to attribute a rating to |

And two events isolate one blocking rule each. Asha holds a **confirmed** booking
for the called-off gig and it started 20 days ago, so only its `CANCELLED` status
can reject her; she **cancelled** her own booking for the heritage walk, so only
the missing confirmed booking can reject that one.

Everyone signs in with `Password123!`.

---

## Known limitation this demo surfaces

The strategy census at the end of the `api` run reports which code paths fired:

```
CATEGORY_AFFINITY      11
ORGANIZER_AFFINITY      4
CATEGORY_POPULARITY     3
GLOBAL_POPULARITY       1
```

`USER_BASED_CF`, `ITEM_BASED_CF` and `HYBRID_CF` never appear — and cannot, as
the recommendation flow is currently written. Two rules are disjoint:

- a rating requires `startDateTime <= now` (you can only rate what happened)
- a candidate requires `startDateTime > now` (only future events are suggestable)

So no candidate event can ever carry a rating, and the three direct-prediction
branches are unreachable from `GET /recommendations/me`. What actually carries
personalisation there is the neighbourhood-affinity bridge: neighbours are still
found by full Pearson collaborative filtering, then their taste is transferred
onto unrated future events through category and organizer.

Those three branches are not dead code overall — `GET
/recommendations/events/{id}/similar` exercises item-based CF directly (see step
9), and all three are covered by `CollaborativeFilteringEngineTest`.

To make them fire in the main flow, the candidate query would need to admit
events that have started but not finished (`ONGOING`, `endDateTime > now`) —
events people can still join *and* rate. That is a deliberate product decision
about what should be recommendable, so it has been left alone.

---

## Tearing down

```bash
# stop the 8081 backend, then
java -cp "$PG_JAR" demo/CreateDemoDb.java   # drops and recreates the database
```

Or drop it entirely: `DROP DATABASE eventconnect_demo;`
