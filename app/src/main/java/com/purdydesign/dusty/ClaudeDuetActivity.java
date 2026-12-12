package com.purdydesign.dusty;

/* Dusty Duet: Claude Duet on the web. Shares its sign-in and its switches
   with the Dusty Claude icon, since both are claude.ai. */
public class ClaudeDuetActivity extends ClaudeActivity {
 @Override String home() { return "https://claude.ai/messages"; }
 @Override String siteName() { return "Dusty Duet"; }
}
