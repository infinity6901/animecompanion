# Anime.com Reborn (recovered companion)

A functional Android companion/rebuild built from data recovered from **Anime.com** (`com.anime.dotcom` v1.8.0, versionCode 208).

> **Note:** This is a fan-made rebuild for offline/local functionality. The original app's private backend (Firebase auth, private GraphQL, chat, notifications, shop/billing) is not recoverable from the APK alone, so this app uses recovered assets, local data, public APIs, and the real anime.com site.

## Features
- **Home** — recovered Anime.com landing art, poster carousel, live Trending feed (AniList public API), quick actions.
- **Discover** — Trending / Seasonal / Popular + live AniList search + genre/trait filter chips + "For You" recommendations + season rail.
- **My List** — local watchlist tracker (status/progress/score/notes/priority/dates), text import, sort/filter.
- **Games** — Word Puzzle (Apothecary, real recovered data), Character Guess (real recovered guess pool), **Blur Quiz**, **Quote Quiz**, **Reel / Poster Gallery** (ExoPlayer + recovered stage video + posters).
- **Profile** — companion avatar dress-up (eye/hat/shirt/pants/shoes/full outfit from recovered `avatar_category_*` drawables), watch stats, aura mock.
- **Community Feed** — local read-only feed generated from your watchlist + recovered community imagery.
- **Notifications** — local notification log (list updates, quests, airing alerts; no push backend).
- **Messages** — DM placeholder → in-app browser to the real anime.com site.
- **Browse** — in-app WebView to `https://www.anime.com/`.

## Build
```
cd AnimeDotComReborn
./gradlew assembleDebug     # (Windows: .\gradlew.bat assembleDebug)
```

Release build is signed with the same keystore as debug when `keystore.properties` is present.

## Source recovery
Decompiled recovery lives in `C:\SOUGATA\REA\Anime.com-recovered` (jadx output + extracted assets) and `C:\Users\souga\Downloads\Anime_decompiled.zip`.

## CI / QA
GitHub Actions workflow: `.github/workflows/qa-build-test.yml` (Plan → Gate 1 build/unit/lint → Release APK → Stage 2 emulator checks → QA report → Publish).
