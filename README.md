# Anime.com Reborn (recovered companion)

A small offline Android app rebuilt from data recovered from **Anime.com** (com.anime.dotcom, v1.8.0, versionCode 208).

## What this is
- A clean-room companion/viewer app built from recovered assets/data (not the original proprietary app source).
- Includes recovered content found in the APK/XAPK:
  - guess-pool character data (guess-pool.json)
  - Apothecary word puzzle data (ApothecaryWordPuzzleDailyOrder.json, ApothecaryWordPuzzleValidGuesses.json)
  - recovered landing posters / assets / manifest

## Features
- Home: summary of recovered content
- Guess Pool: searchable list of recovered characters/franchises/aliases
- Word Puzzle: playable 5-letter puzzle using recovered word lists
- Recovered assets browser/preview

## Build
`powershell
cd AnimeDotComReborn
.\gradlew.bat assembleDebug
`

## Source recovery
Decompiled recovery lives in C:\SOUGATA\REA\Anime.com-recovered (jadx output + extracted assets).
