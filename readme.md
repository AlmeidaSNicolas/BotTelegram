# 🌍 Geopolitics Telegram Bot

> Autonomous bot in Vanilla Java for monitoring, curating, translating, and broadcasting geopolitical news directly to Telegram.

**Status:** Live on Telegram — https://t.me/geopoliticaNews

Actively developed in public sprints.

---

## 🎯 What it does

Monitors 14 hand-picked international outlets, filters for genuine geopolitical relevance using a two-axis boolean query, translates headlines and summaries from English to Portuguese via DeepL, and delivers formatted alerts to a Telegram channel — with two-layer deduplication and failure resilience.

**Coverage:**

| Tag | Topics |
|---|---|
| `[Conflito]` | Armed conflict, military movements, diplomatic tensions, nuclear programs, naval disputes, sovereignty |
| `[Economia]` | Sanctions, tariffs, trade war, semiconductors, supply chains, strategic exports |
| `[Tech]` | Chip export controls, semiconductor subsidies and bans, foundries, AI hardware, technology policy as state action |

**Regions in focus:** United States, China, Taiwan, Iran, Japan, Brazil.

---

## 🏗️ Architecture

The system is organized in clearly separated layers, each with a single responsibility:

```
src/com/nicolas/botTelegram/
├── model/
│   ├── Noticia.java                # Immutable domain object (title, summary, url)
│   ├── ArticleDTO.java             # Maps raw JSON article fields from NewsAPI
│   └── NewsAPIResponseDTO.java     # Maps root JSON response from NewsAPI
├── service/
│   ├── NewsService.java            # Curated query + HTTP fetch + Gson parsing
│   ├── TranslationService.java     # EN → PT translation via DeepL API
│   └── TelegramService.java        # HTML message formatting + Bot API delivery
├── botOrchestrator/
│   └── BotOrchestrator.java        # Coordinates fetch → dedupe → translate → reserve → send (release on failure)
├── repository/
│   └── NoticiaRepository.java      # JDBC persistence: reserva atômica + liberação em falha de envio
├── util/
│   └── UrlNormalizador.java        # Canonical URL: removes tracking params, fragment and trailing slash
└── config/
    ├── AppConfig.java              # Environment variables + curated query constants (Conflito, Economia, Tech)
    └── DataBaseConfig.java         # PostgreSQL connection via DriverManager
```

**Key architectural decisions:**
- `Noticia` is immutable — full constructor, no setters
- `ArticleDTO` mirrors the external JSON structure — decoupled from the domain model
- `BotOrchestrator` owns the orchestration loop — services are single-responsibility
- Category is passed as a parameter, not stored on `Noticia` — it describes *how the article was fetched*, not what it is
- `AppConfig` reads all secrets from environment variables — nothing hardcoded
- `try-catch` in the orchestrator absorbs network failures without crashing the bot
- `PreparedStatement` always — never raw SQL string concatenation (SQL Injection prevention)
- Deduplication in three layers: `jaExiste()` pre-check, atomic reservation (`INSERT ... ON CONFLICT DO NOTHING`) before sending, and `UNIQUE` constraint on the database
- URLs are normalized at the entry point (`ArticleDTO`), so the dedupe check, the database and the Telegram link all use the same canonical URL

---

## 🔍 The curation layer

The hardest problem was not making the bot work — it was making it useful.

An early version searched for `USA` and returned a Love Island season finale, a bald eagle, and a travel advisory about diarrhea. Nothing was broken. The query was simply too naive: `USA` is a generic token that appears in any American text.

Three mechanisms fixed it:

**1. Two-axis boolean query.** A place alone is not enough. Every article must match a region *and* a geopolitical theme:

```java
"(Iran OR \"United States\" OR Taiwan OR Brazil OR China OR Japan) AND (war OR military OR conflict OR tensions OR defense OR nuclear OR navy OR sovereignty)"
```

**2. Domain whitelist.** NewsAPI's `everything` endpoint spans ~150,000 sources. Restricting to 14 curated outlets is deterministic — if Reuters did not publish it, it never arrives. Results dropped from 19,761 to 85.

**3. `sortBy=relevancy`.** The default `publishedAt` returns the *newest* matches, not the *best* ones — the wrong axis for a curation product.

> **Note:** the `q` parameter must be URL-encoded. Without it, the API silently returns `totalResults: 0` with `status: ok` — no error at all.

**Sources:** Reuters · AP · AFP · BBC · Al Jazeera · DW · France 24 · Foreign Policy · Foreign Affairs · The Diplomat · CSIS · South China Morning Post · Japan Times · Arctic Today

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 (Vanilla, no Spring) |
| Build Tool | Maven |
| Database | PostgreSQL 16 |
| Infrastructure | Docker + docker-compose |
| HTTP Client | OkHttp 5.4.0 |
| JSON Parsing | Gson 2.14.0 |
| DB Driver | PostgreSQL JDBC 42.7.12 |
| News Source | NewsAPI.org |
| Translation | DeepL API (Free Tier) |
| Delivery | Telegram Bot API |

---

## ⚙️ Business Rules

- **Execution schedule:** runs twice a day via GitHub Actions at **06:00** and **19:00 Brasília time (UTC-3)**, i.e. `09:00` and `22:00 UTC`. The two runs are 13h and 11h apart, not 12h, because the times were chosen to match the Brasília morning and evening. Scheduled runs on GitHub can start a few minutes late under load.
- **Deduplication:** `jaExiste(url)` before processing, atomic reservation before sending, and `UNIQUE` constraint on `url_original` at the DB layer. The same story can arrive from more than one query (e.g. a chip export restriction in both Economia and Tech); the second arrival is counted as *já existente* and not sent again
- **Different outlets, same story:** deduplication compares URLs, not titles. Two outlets covering the same event are both delivered on purpose, so readers can compare angles
- **Failed send:** if the Telegram delivery fails, the reservation is released so the article is retried on the next run
- **Translation economy:** deduplication runs *before* translation — no DeepL quota spent on articles that will be discarded
- **Resilience:** network failures and API timeouts are caught and logged — the bot survives for the next cycle
- **Translation fallback:** if DeepL fails, the article is delivered in English with an `[EN]` marker rather than dropped
- **Language:** all news fetched in English (`language=en`, `pageSize=5`), translated to Portuguese before delivery

---

## 💬 Message format

Messages are sent with `parse_mode=HTML` and link previews disabled, for a minimal mobile-first feed:

```
[Conflito]

<b>US launches strikes on Iran after attempted attack on troops</b>

Summary translated to Portuguese, two to three lines.

<a href="...">Ler Materia</a>
```

---

## 🚀 Sprint Progress

- [x] Domain model (`Noticia` — immutable)
- [x] `ArticleDTO` + `NewsAPIResponseDTO` — JSON → object mapping via Gson
- [x] `NewsService` — real HTTP call + Gson parsing
- [x] `AppConfig` — environment variables, `.env` protected by `.gitignore`
- [x] `DataBaseConfig` — PostgreSQL connection via DriverManager
- [x] `NoticiaRepository` — JDBC: `reservar()` + `liberar()` + `jaExiste()` with PreparedStatement
- [x] PostgreSQL 16 running in Docker with `init.sql` auto-executed on startup
- [x] `BotOrchestrator` — full pipeline: fetch → dedupe → translate → reserve → send (release on failure)
- [x] `UrlNormalizador` — canonical URLs (tracking params, fragment and trailing slash removed)
- [x] **Tech coverage** — `QUERY_GEOPOLITICA_TECH` as a third cycle, shown in the private run summary
- [x] **Curation layer** — boolean query, domain whitelist, `sortBy=relevancy`, URL encoding
- [x] **DeepL API integration** — real EN → PT translation
- [x] **Telegram Bot API integration** — HTML formatting, live on a public channel
- [x] GitHub Actions — automated runs at 06:00 and 19:00 (Brasília), no own server
- [x] Neon PostgreSQL — hosted database reachable from GitHub Actions

---

## 🗄️ Database

```sql
CREATE TABLE IF NOT EXISTS noticias_enviadas (
    id           SERIAL PRIMARY KEY,
    titulo       VARCHAR(255) NOT NULL,
    url_original TEXT UNIQUE NOT NULL,
    data_envio   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

The `UNIQUE` constraint on `url_original` is a second line of defense — even if the application logic fails, the database rejects repeated inserts.

---

## 🔧 Setup

### Prerequisites
- Java 17+
- Maven
- Docker

### Environment Variables

Create a `.env` file in the project root (never commit this file):

```
TELEGRAM_BOT_TOKEN=your_token_here
TELEGRAM_CHAT_ID=your_channel_id_here
TELEGRAM_ADMIN_CHAT_ID=your_private_chat_id_here
NEWS_API_KEY=your_newsapi_key_here
DEEPL_API_KEY=your_deepl_key_here
DB_URL=jdbc:postgresql://localhost:5432/bancoBotTelegram
DB_USER=your_db_user
DB_PASSWORD=your_db_password
```

> To post to a channel, the bot must be added as an **administrator** with *post messages* permission. Channel IDs are negative (e.g. `-100...`).

### Running

```bash
# Start PostgreSQL via Docker
docker-compose up -d

# Build and run (executes one cycle and exits)
mvn compile exec:java -Dexec.mainClass="com.nicolas.botTelegram.Main"
```

The process runs **one cycle and exits**. Exit code `0` means both cycles finished; `1` means something failed and the GitHub Actions run is marked as failed.

---

## ⏰ Automated execution (GitHub Actions)

The workflow in `.github/workflows/run-bot.yml` runs the bot on a schedule, without a server of our own:

| When (Brasília, UTC-3) | When (UTC, used by the cron) |
|---|---|
| 06:00 | 09:00 |
| 19:00 | 22:00 |

It can also be started by hand from the **Actions** tab (`workflow_dispatch`).

**Secrets** (Settings → Secrets and variables → Actions) that the workflow reads:

| Secret | Value |
|---|---|
| `DB_URL` | JDBC URL of the Neon database (`jdbc:postgresql://...`). Neon usually requires `?sslmode=require` |
| `DB_USER` | Neon database user |
| `DB_PASSWORD` | Neon database password |
| `TELEGRAM_BOT_TOKEN` | Telegram bot token |
| `TELEGRAM_CHAT_ID` | Channel ID (negative, e.g. `-100...`) |
| `TELEGRAM_ADMIN_CHAT_ID` | Private chat ID for run summaries and failure alerts (optional; falls back to `TELEGRAM_CHAT_ID`) |
| `NEWS_API_KEY` | NewsAPI key |
| `DEEPL_API_KEY` | DeepL key |

Locally, the same values come from `.env`. In GitHub Actions there is no `.env`, so the values come from the secrets above.

---

## 🗺️ Roadmap

**V1 (current)** — autonomous broadcast to a single channel with a fixed curated query.

**V2** — multi-chat with per-user subscriptions: each chat defines its own regions and themes via Telegram commands, requiring `getUpdates` polling, a subscribers table, and per-user deduplication.

---

## 📌 Development Workflow

Each feature sprint is developed in a separate Git branch, simulating real team workflows (e.g. `DTOservice`, `Deepl-Integration-Test`).

---

*Developed as a consolidation project in Software Architecture and Java Backend — 4th semester, Software Engineering.*
