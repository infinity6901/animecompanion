# AnimeDotComReborn - Recovery Comparison & Improvement Plan

> **STATUS UPDATE (Phase log):** Phase 1+2 ✅ green · Phase 3 ✅ green · Phase 4 ✅ green · Phase 5 ✅ green (fixed BottomNavigationView max-5 crash + build file restore) · Phase 6 ✅ green (feed/notifications/DM). CI workflow `qa-build-test.yml` green end-to-end on all stages for latest runs. Phase 8 (library tools: stats, backup/restore, CSV, AniList/MAL import) added on branch `claude/library-tools`; maps to the original's onboarding import operations (`AndroidOnboardingAniListPreview`, `AndroidOnboardingMalPreview`) using public data only.

This document compares **(A) the original Anime.com app** (`com.anime.dotcom` v1.8.0/208), **(B) the new recovered bundle** (`C:\Users\souga\Downloads\Anime_decompiled.zip`), **(C) our existing recovered copy** (`C:\SOUGATA\REA\Anime.com-recovered`), and **(D) our current app** (`C:\SOUGATA\REA\AnimeDotComReborn`, `com.infinity.animecompanion` v1.0/1). It then lays out a prioritized plan to move closer to a functional 1:1 clone.

---

## 1. Source inventory — what each input actually contains

| Source | Location | Scope | Usable for rebuild? |
|--------|----------|-------|---------------------|
| **A — Original manifest + resources** | `Anime.com-recovered/decompiled/resources/` | `AndroidManifest.xml`, `res/` (161 files: drawables/values/fonts/layouts/mipmaps), no buildable code | Yes — visual identity, colors, fonts, deep-link host list, permissions |
| **A — Original decompiled Java** | `Anime.com-recovered/decompiled/sources/com/anime/` (106 files) + `core/api/` obfuscated | App-owned classes + obfuscated API layer | Partial — behavior reference only; heavily R8-stripped/obfuscated |
| **B — New recovered bundle** | `Anime_decompiled.zip` | `src/java/recovered/` (3,597 recovered-named model classes), `graphql/` (299 extracted queries/mutations), `smali/` (18,543 bytecode), `fallback/` (1,349 low-level), `recovered.tiny` (name mapping, 3,598 classes/6,364 fields), plus same `src/res/` + `src/assets/` + `AndroidManifest.xml` | **High value** — real API contract (GraphQL), real domain model names, real feature list |
| **B — assets** | `Anime_decompiled.zip` `src/assets/` (52 files) | `guess-pool.json`, `ApothecaryWordPuzzleDailyOrder.json`, `ApothecaryWordPuzzleValidGuesses.json`, `profile-reel.html`, `auth_landing/` (28 posters + 2 mp4 + stills), `spine/` chibi assets, `font-licenses/` | **Identical** to what our app already bundles (52/52 match) |
| **D — Our app** | `AnimeDotComReborn/app/src/main/` | 17 Kotlin files, views + fragments, AniList public API, local SharedPreferences list store, recovered assets, WebView browse to anime.com | Current baseline |

**Key finding:** The new zip (B) adds almost no *new* assets or resources beyond what we already have — the 52 assets and 161 res files match our existing `Anime.com-recovered` copy exactly (only extra files are `dexopt/baseline.prof`/`.profm`, not needed). The real new value is the **recovered model names + 299 GraphQL operations + `recovered.tiny` mapping**, which tell us precisely what screens and data the original app had.

---

## 2. Feature comparison — Original vs Our app

| Feature area | Original `com.anime.dotcom` (from manifest/graphql/recovered.tiny) | Our app (`AnimeDotComReborn`) | Gap |
|--------------|-------------------------------------------------------------------|-------------------------------|-----|
| **App identity** | `com.anime.dotcom`, v1.8.0/208, minSdk32/targetSdk36 | `com.infinity.animecompanion`, v1.0/1, minSdk26/targetSdk34 | Package/version differ by design (clone, not impostor) |
| **UI toolkit** | Jetpack Compose (Material3), dark theme, top nav bar + avatar | View-based Fragments + BottomNavigation, Material3 dark | Acceptable visual parity; Compose not required |
| **Primary colors** | `#fff60469` notification/pink accent, `#fffafafa` window bg (light mode) | `#F60469` accent, `#101010` dark bg | Accent matches (pink). We chose dark mode intentionally |
| **Fonts** | Anton, Chewy (meme), Replica LL, Roboto numbers, Soehne | System defaults | Minor visual gap |
| **Auth** | Google Sign-In, Firebase Auth, biometric, profile | None (offline-first) | Deliberate — no backend credentials recoverable |
| **Home / feed** | Community feed: shows watching/dropped/finished/paused/wants, S1 EP2 chips, labels (Added/Dropped/Finished/Guide/Meme/News/Paused/Poll/Post/Rated/Review/Started watching/3x3/Tier list/Wants to watch) | Home: recovered poster carousel + live Trending feed (AniList) + quick actions | Partial — we have trending, not the community feed |
| **Watchlist / My List** | Titles, watch status, progress, watch dates, seasons, add/remove, ratings, import (AniList text import V2) | My List: local entries, status/progress/score, +1 ep, filters | Close — missing watch dates/seasons/import |
| **Discover / Browse** | Shows browse (sort/filter/traits/genres/country), season rail, recommendations (standard/contrarian/trendsetter/discover-for-you), search, three-by-three, tier lists, polls, memes | Discover: Trending/Seasonal/Popular + search (AniList) | Partial — missing traits, recommendations, 3x3, tier lists, polls, memes |
| **Show detail / page** | Show page, poster crop (square/landscape/backdrop), installment ID, slug, catalog type, season count, next/latest aired episode, vote average/count, translation, adult status | AnimeDetailDialog: cover/banner, meta, genres, score, list controls, AniList link | Close — missing backdrop, season rail, next-episode info |
| **Episodes / airing** | Next airing episode, latest aired date, episode discussion, ratings per episode, watch guide drafts | None | Gap |
| **Profile** | User profile, bio, avatar outfit (eye/hat/shirt/pants/shoes/full outfit), taste axes, personality, aura level snapshot, profile reel, merch favorites | None | Gap |
| **Quests / Aura** | Weekly quests, special quests, quest season recap, aura progression, level up, global level reward catalog | None | Gap |
| **Games** | Word puzzle (Apothecary), blur-quiz, guess-the-character (blur), Attack on Titan game, quote quiz | Word puzzle (real data) + Character Guess (real data) in Games tab | Close — missing blur-quiz, quote-quiz, AoT game |
| **Reels** | Profile reel videos (ExoPlayer), reel playback | ReelsFragment: profile-reel.html (WebView) + poster gallery | Partial — static HTML, no video playback |
| **Community / social** | Community posts, comments, saves, shares, follows, followers, mutuals, DM/chat, presence, post reactions, post img expand | None | Gap |
| **Notifications** | Firebase push, notification settings, mark-as-read, mute context, delivery endpoint | None | Gap |
| **Merch / Shop** | Blind box reveals, merch products by slug, favorites | None | Gap |
| **Chat / DM** | Direct messages, conversations, customization, read receipts | None | Gap |
| **Deep links** | `anime.com`/`www.anime.com` → `/`, `/notifications`, `/messages`, `/news`, `/profile`, `/shows`, `/post/`, `/lists/`, `/list/`, `/community/`, `/c/`, `/u/`, `/shows/`, `/show/`, `/characters/`, `/people/`, `/news/`, `/games/...` | Browse tab loads `https://www.anime.com/` | Partial — we open the site; no intent-filter deep-link handling |
| **Billing** | Play Billing v9.1.0, license check | None | Deliberate (free app) |
| **Analytics / telemetry** | Firebase, DataDog RUM, PostHog, Facebook SDK | None | Deliberate (privacy) |
| **Offline data** | Room DB (multi-instance), WorkManager | SharedPreferences list store | Close for list; Room not needed for our scope |

**Bottom line:** Our app already covers the highest-value, fully-recoverable pieces (Home art, Word Puzzle, Character Guess, Reels gallery, local My List, live Discover via AniList, in-app site browse). The largest gaps are **Profile/Avatar/Aura, Watchlist dates/seasons/import, Show detail (backdrop/season/next-episode), Community feed/posts, Notifications, Chat/DM, Reels video, Quests, Merch**, and **search/browse traits**.

---

## 3. What the new zip (B) gives us to close the gaps

The 299 GraphQL operations and `recovered.tiny` recovered names define the exact original data contract. The most relevant original operations we can model locally/mock:

- `AndroidHomeFeed.query.graphql` — home feed (episodes, labels, posts)
- `AndroidShowsBrowse.query.graphql` — shows browse (sort, filter, traits, pagination, country/language)
- `AndroidSeasonRail.query.graphql` — season rail (airing calendar)
- `AndroidViewerWatchlist.query.graphql` / `AndroidWatchlist*.graphql` — watchlist titles, progress, dates
- `AndroidAddToWatchList.mutation.graphql` — add to watchlist
- `AndroidOnboardingRecommendations.query.graphql` — recommendations (standard/contrarian/trendsetter/discover-for-you)
- `AndroidThreeByThreeCharacterShows.query.graphql` — 3x3
- `AndroidShowReviewsQueryOp` — reviews
- `AndroidNotifications.query.graphql` + mutations — notifications
- `AndroidWeeklyQuestDashboard.query.graphql` / `AndroidMySpecialQuest*` — quests/aura
- `AndroidProfile*.graphql` — profile, avatar, taste
- `AndroidDirectMessages.query.graphql` — DM
- `AndroidMyMerchFavoritesQueryOp` — merch

These tell us *what* screens/data to build and *what fields* each carries (id, installmentId, slug, showPageSlug, type, catalogType, seasonCount, seasonPremiere, voteAverage, nextAiringEpisode, posterImageUrl, backdropImageUrl, genres, summary, ratingCount, avgRating, etc.).

`recovered.tiny` gives clean domain names for models (e.g. `FeedYourWeekAiring`, `AuraLevelSnapshot`, `QuestAction`, `Profile_a02`, `Watchlist...`, `ReelPlayerSetup`, `ChatCustomization`), so our new models can mirror the original structure.

---

## 4. Improvement plan (prioritized, offline-first, no private backend)

**Guiding constraint:** The original app's private backend (Firebase Auth, GraphQL API, chat, notifications, shop billing) is NOT recoverable and must not be impersonated. Every improvement below is either (a) local/mock data shaped to the original recovered models, (b) public AniList API, or (c) the real `anime.com` site in the Browse tab.

### Phase 1 — Polish parity & visual identity (quick wins)

1. **Colors/fonts from recovered res**: Adopt recovered `notification_accent` `#fff60469` as primary accent (already close), add recovered drawable names where meaningful (e.g. `ic_profile_reel_film`, `share_profile_reel`, `rating_share_logo`). Add recovered fonts (Anton/Chewy for display/meme headings, Soehne for UI) as `res/font/` assets.
2. **Bottom-nav label + icon polish**: keep 5 tabs (Home, Discover, My List, Games, More) but use recovered-style labels and monochrome/colored icons; add `contentDescription` for accessibility.
3. **Manifest**: keep minSdk 26/targetSdk 34 (our choice), add `POST_NOTIFICATIONS` permission + notification channel stub for future local notifications; keep single-task launch mode + portrait orientation matching original.
4. **About screen**: add recovered build info (com.anime.dotcom v1.8.0/208, assets count, GraphQL op count) and a clear "this is a fan rebuild, not the original service" notice.

### Phase 2 — Watchlist depth (closest to original, fully local)

5. **Watchlist entries**: add `startedAt`, `finishedAt`, `rewatchCount`, `notes`, `priority`, `hidden`, `dates` (season-based). Mirror `AndroidViewerWatchlist` / `WatchlistProgressRail` fields.
6. **Import from text**: add "Apply Raw Text Watch List Import V2"-style importer (paste AniList/MAL-style text, parse into local entries) — matches original `ApplyRawTextWatchListImportV2`.
7. **Watchlist rails**: group list by status (Watching/Planning/Completed/On Hold/Dropped) with progress bars and season rails; show "next airing" badge where AniList data allows.
8. **Sort/filter**: Watchlist sort selected (matches original `WatchlistSortSelected`), filter by status, search within list.

### Phase 3 — Show detail & Discover depth

9. **Show detail screen** (replace dialog with full screen): backdrop image, square+landscape posters, season count, season premiere, next/latest aired episode, vote average/count, genres, summary, adult flag, language/country, AniList link + anime.com site link.
10. **Discover enhancements**: season rail (currently airing/upcoming), traits/genre filter chips, recommendations row ("For You"-style using local mock shaped to `AndroidOnboardingRecommendations`), three-by-three character grid (mock), tier-list placeholder, poll placeholder.
11. **Search**: debounced search with recent-searches local history; show categories (anime/manga/person) if AniList returns.

### Phase 4 — Games expansion (recovered data)

12. **Blur-quiz**: "Guess the character from blurred image" using recovered `chibi_*.png` + `blind_box_costume_*.webp` as blur candidates; validate against recovered guess-pool names.
13. **Quote-quiz**: daily quote quiz shaped to `AndroidCommunityQuoteQuizDailyPuzzleQueryOp` (mock quotes from recovered pool).
14. **Profile Reel video**: replace static HTML with ExoPlayer playback of recovered `auth_landing/stage-light.mp4`/`stage-dark.mp4` (or placeholder), plus reel poster grid.
15. **Word puzzle**: keep; add daily-order tracking from `ApothecaryWordPuzzleDailyOrder.json` (date-gated daily word).

### Phase 5 — Profile / Avatar / Aura (local mock)

16. **Profile screen**: local "my profile" — avatar parts (eye/hat/shirt/pants/shoes from recovered `avatar_category_*` drawables), bio, watch stats (hours, count, completed), aura level (mock progression from `AuraLevelSnapshot` style), taste axes.
17. **Avatar dress-up**: pick avatar parts, persist locally. Uses recovered chibi/spine assets as visual reference.
18. **Quests dashboard**: local weekly/special quest list with progress, aura rewards (mock), "Complete quest" toast.

### Phase 6 — Community / Notifications / Chat (read-only or local-only)

19. **Community feed (read-only mock)**: local feed items shaped to original labels (Started watching/Finished/Dropped/Rated/Review/3x3/Tier list/Post/Meme/News/Poll) using the user's own watchlist + recovered post images; no real posting/backend.
20. **Notifications center**: local notification log (list additions, quest reminders, airing alerts computed locally) — no Firebase.
21. **Chat/DM**: placeholder stub explaining original had DM; link to anime.com site messages via Browse tab.

### Phase 7 — Build/CI hygiene

22. **Same-key signing** (already done): debug + release sign with `animecompanion-release.jks` via `keystore.properties`; CI `SIGNING_KEY`/`KEY_STORE_PASSWORD`/`ALIAS`/`KEY_PASSWORD` secrets.
23. **QA workflow**: keep `.github/workflows/qa-build-test.yml` (Plan → Gate 1 build/unit/lint → Release APK → Stage 2 emulator → QA report → Publish). Monitor runs until green; fix failures iteratively (as done for run `48168280120`).
24. **ProGuard/R8**: enable minify for release once stable; keep `proguard-rules.pro` for model/ Gson classes.
25. **README artifact sizes**: keep accurate after each release.

---

## 5. Suggested first implementation batch (Phase 1 + part of Phase 2)

Start here because it's fully offline, uses recovered data, and needs no new network dependencies:

1. **Add recovered fonts + accent color + notification permission** to `res/`.
2. **Extend `ListEntry`** with `startedAt`, `finishedAt`, `notes`, `priority`, `hidden`; persist via existing `ListStore` (Gson in SharedPreferences).
3. **Replace `AnimeDetailDialog`** with a full-screen `AnimeDetailFragment`: backdrop, posters, season info, next aired, genres, score, list controls.
4. **Add season rail + recommendations rows** to Discover using local mock shaped to recovered GraphQL fields + AniList fallback.
5. **Add Blur-quiz game** using recovered chibi/costume images.
6. **Add Profile screen stub** (avatar parts grid + watch stats) using recovered `avatar_category_*` drawables.
7. **Update `MoreFragment`** to list new screens + recovered build info.
8. **Commit + push**, watch QA CI run (`qa-build-test.yml`) until green, fix failures.

---

## 6. Files to create / modify in `AnimeDotComReborn`

**Modify:**
- `app/src/main/res/values/colors.xml` — add recovered accent + font colors
- `app/src/main/res/values/themes.xml` — accent/status bar
- `app/src/main/res/values/strings.xml` — new screen titles, import text, profile/quest strings
- `app/src/main/res/font/*.ttf` — Anton, Chewy, Soehne (copy from recovered zip `font-licenses` note; TTFs are in original `src/res/font` — 9 font files)
- `app/src/main/AndroidManifest.xml` — `POST_NOTIFICATIONS`, launchMode singleTask, portrait
- `app/src/main/res/menu/bottom_nav.xml` — keep 5 tabs, add labels/icons
- `app/src/main/java/com/infinity/animecompanion/Models.kt` — extend `ListEntry`, add `WatchEntry`, `Quest`, `AvatarPart`, `NotificationItem`
- `app/src/main/java/com/infinity/animecompanion/RecoveredData.kt` / `ListStore` — extended store with dates/notes/import
- `app/src/main/java/com/infinity/animecompanion/MainActivity.kt` — add `openDetail(item)`, `openProfile()`
- `app/src/main/java/com/infinity/animecompanion/HomeFragment.kt` — season rail + recommendations row
- `app/src/main/java/com/infinity/animecompanion/DiscoverFragment.kt` — traits/genre chips, season rail
- `app/src/main/java/com/infinity/animecompanion/MyListFragment.kt` — dates, sort, filters, import
- `app/src/main/java/com/infinity/animecompanion/AnimeDetailDialog.kt` → `AnimeDetailFragment.kt` (full screen)
- `app/src/main/java/com/infinity/animecompanion/GamesFragment.kt` — add Blur-quiz + Quote-quiz tabs
- `app/src/main/java/com/infinity/animecompanion/MoreFragment.kt` — profile/quests/build info
- `app/build.gradle.kts` — enable release minify once stable; keep signing config

**Create:**
- `app/src/main/java/com/infinity/animecompanion/AnimeDetailFragment.kt`
- `app/src/main/java/com/infinity/animecompanion/ProfileFragment.kt`
- `app/src/main/java/com/infinity/animecompanion/BlurQuizFragment.kt`
- `app/src/main/java/com/infinity/animecompanion/QuoteQuizFragment.kt`
- `app/src/main/java/com/infinity/animecompanion/FeedFragment.kt` (read-only community mock)
- `app/src/main/java/com/infinity/animecompanion/NotificationsFragment.kt` (local log)
- `app/src/main/java/com/infinity/animecompanion/WatchlistImporter.kt`
- `app/src/main/res/layout/fragment_anime_detail.xml`, `fragment_profile.xml`, `fragment_blur_quiz.xml`, `fragment_feed.xml`
- `app/src/main/res/menu/` for detail/profile actions
- `RECOVERY_COMPARISON_PLAN.md` (this document)

---

## 7. How to verify against the original

- Visual: compare our accent `#F60469` to original `notification_accent` `#fff60469` (match). Compare fonts (Anton/Chewy/Soehne from recovered `res/font`).
- Data shape: our `ListEntry`/new models should mirror recovered GraphQL fields (id, slug, title, cover/poster, backdrop, seasonCount, voteAverage, nextAiringEpisode, status, progress, score, dates).
- Feature coverage: each recovered GraphQL op (`AndroidHomeFeed`, `AndroidShowsBrowse`, `AndroidViewerWatchlist`, `AndroidWeeklyQuestDashboard`, `AndroidProfile*`, `AndroidNotifications*`, `AndroidDirectMessages*`) maps to a screen or a deliberate stub.
- CI: every change runs through `.github/workflows/qa-build-test.yml`; release APKs published to GitHub Releases `v${VERSION}-r${run_number}` signed with the same key.

---

**Bottom line:** Our app already nails the recoverable core (Home art, Word Puzzle, Character Guess, Reels gallery, local My List, live Discover, site browse). The next highest-impact work is **Watchlist depth (dates/seasons/import), Show detail (backdrop/season/next-episode), Discover (season rail/recommendations/traits), Games (blur-quiz/quote-quiz), and Profile/Avatar/Aura** — all buildable offline using the recovered models/GraphQL contract from the new zip plus AniList public data, without ever touching the original's private backend.