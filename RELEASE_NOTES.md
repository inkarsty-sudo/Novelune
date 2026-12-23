# Novelune 0.0.5 alpha

## Fixed: chapters losing text
In every earlier version, switching chapters without typing could erase the chapter you left, and switching again after typing could write one chapter's text into another. Both are fixed, and the last words you type are now saved when you leave the editor. Updating is strongly recommended.

## Before you install
This APK is debug-signed, and its signing key may differ from the version on your phone. If Android refuses to update the app, you have to uninstall the old version first, **which deletes your library from the phone**. So:

1. In the old version, go to Settings and export a backup file.
2. Install this version, uninstalling the old one if Android asks.
3. In Settings, restore the backup file.

Backups hold books, chapters, Story Bible entries and daily word counts. They do **not** hold chapter tags, plans, backlog ideas, the Story Bible's free notes card, word targets, settings or cover images. Copy anything important from those by hand first.

## New
- **Story database:** every Story Bible entry has its own page with a profile, custom fields, nicknames, status and relationships, plus the chapters it appears in, found automatically by name. New Locations, Items and Factions sections.
- **Timeline:** story events in the order they happen, linked to characters, places and chapters.
- **In this chapter:** the editor's Story Bible panel shows who and what appears in the open chapter.
- **AI assistant (optional):** rewrite, expand, shorten, continue, brainstorm or get feedback using your own API key with an OpenAI-compatible provider. It can include your story notes on the characters and places involved. Your key can be remembered, encrypted, on the phone.
- **Snapshots:** save, restore and delete copies of your library on the phone, in Settings.
- **HTML export:** save a book as one printable page with a table of contents.

## Privacy
The app now has internet permission, used only for the AI assistant. Nothing is sent until you tap Send. Everything else works offline.

This is an alpha: the build and its automated tests pass, but the new screens have had little testing on real phones.
