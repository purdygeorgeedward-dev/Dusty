# Dusty push log

Times are Mountain Time (America/Denver).

## Dec 12, 2026, 4:53 AM - first Dusty push (branch main)
- Renamed WebDuster to Dusty: package com.purdydesign.dusty, app name Dusty, project name Dusty.
- Build workflow now manual only (Run workflow); the push trigger is commented out.
- Removed (commented out) WebDuster's button bar; Settings moved to the icon's long-press menu.
- Added assets/dusty-rules.css (switches: hide mic/voice, no animations, no edge fades,
  no sounds, no selection popups, no blur) and assets/dusty-engine.js.
- Added Text settings: line spacing, text size, letter spacing, My CSS.
- Added docs/DEVELOPER_HANDOFF.md and this log.
- No build started.

## Dec 12, 2026, 4:53 AM - build workflow fix (branch main)
- All 3 WebDuster builds (Dec 9, Dec 9, Dec 12) failed at "setup-android": its default
  package list asks for "tools", which no longer exists. Now it installs only platform-tools.
- No build started.

## Dec 12, 2026, 5:05 AM - Claude Duet, Claude and Gemini icons (branch main)
- Three more launcher icons from the same app: Dusty Duet (claude.ai/messages),
  Dusty Claude (claude.ai) and Dusty Gemini (gemini.google.com/app). Each has its own
  long-press Settings and its own task in Recents.
- New rules files: assets/dusty-rules-claude.css (shared by both Claude icons) and
  assets/dusty-rules-gemini.css (most switches: aurora/halo, shimmer, rainbow greeting,
  edge fades, glass blur, mic and Gemini Live).
- Line spacing, text size and letter spacing are shared by all icons; My CSS and the
  switches are kept per site. The ChatGPT icon keeps its old settings.
- Gemini runs signed out: Google refuses sign-in inside apps' built-in browsers.
- No build started.
