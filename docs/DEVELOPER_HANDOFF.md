# Dusty - Developer Handoff

Last updated: Dec 12, 2026, Mountain Time.

## What Dusty is
A plain Android WebView for https://chatgpt.com with switches to cut out extra
stuff. Package `com.purdydesign.dusty`, app name Dusty. Built on the WebDuster
code from Dec 9, 2026 (renamed; WebDuster's button bar and filter list are
commented out, not deleted).

## Files
- `app/src/main/assets/dusty-rules.css` - **the rules file**. Every `@toggle ... @end`
  block is one switch in Settings. Edit this when ChatGPT's page changes.
- `app/src/main/assets/dusty-engine.js` - puts the rules into the page and keeps them
  there; handles the script parts (reduce motion, no smooth scroll, mute sound and
  vibration, selection popups, hide buttons by text). Normally no need to edit.
- `app/src/main/java/com/purdydesign/dusty/MainActivity.java` - the app.
- `app/src/main/res/xml/shortcuts.xml` - the "Settings" item on the icon's long-press menu.
- `.github/workflows/build.yml` - APK build, manual only.

## What it does
- Opens chatgpt.com full screen, no toolbar.
- Stays signed in (cookies and page storage kept, flushed on pause).
- Attach button opens Android's file picker.
- Back goes back in the page; at the first page it leaves the app.
- Links to other sites open in the phone's browser. Stays in-app for chatgpt.com,
  *.chatgpt.com, auth.openai.com, auth0.openai.com.
- No microphone or camera permission, so the page can't use the mic at all.
- Sign in with email. Google sign-in is blocked by Google inside WebViews
  (error 403 disallowed_useragent).

## Settings (long-press the Dusty icon, then Settings)
Switches from the rules file, on by default unless noted:
1. Hide microphone, dictation and voice buttons
2. No animations, transitions or smooth scrolling (also tells the page "reduce motion")
3. No edge fades
4. No page sounds or vibration (also silences Read Aloud while on)
5. No popups when selecting text
6. No frosted-glass blur (off by default)

"Text" button: line spacing, text size (percent, uses WebView text zoom), letter
spacing (em), and a "My CSS" box for your own Stylus-style CSS. Empty box = page default.

## How to build
GitHub, Actions tab, "Build Android APK", Run workflow. The APK is the
`Dusty-debug` artifact (debug-signed, installable by sideloading). The workflow
never runs on push.

## Unverified
- The three WebDuster builds all failed at the Android SDK setup step (missing "tools" package). Fixed Dec 12; not yet run.
- Not built yet with Gradle/CI (no Android SDK in Claude's workspace). The Java
  compiles against Android 14 framework classes (Robolectric android-all) as a check.
- No selector has been seen on the live ChatGPT page: Claude's browser can't open
  chatgpt.com. All come from other people's published scripts (sources and dates
  are in the rules file). Most likely to need fixes: the voice button on ChatGPT's
  newer composer, edge-fade selectors (from Sep 2025), "Ask ChatGPT" selection button
  (Jul 2025).
- "No popups when selecting text" blocks the page's selectionchange events outside
  the message box. If ChatGPT relies on that for something else, turn the switch off.
- WebDuster's four filters (suggestion cards etc.) used test IDs that were never checked;
  kept commented out at the end of the rules file.
- Claude Duet (claude.ai/messages) is not added. Its web login is Google, Apple or an
  emailed link; in a WebView only the email route could work, and whether the link or
  its code finishes the sign-in inside Dusty is unknown.

## Pick-up point
Waiting on a first build and a phone test.
