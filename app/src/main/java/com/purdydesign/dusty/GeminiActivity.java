package com.purdydesign.dusty;

/* Dusty Gemini: gemini.google.com. Rules: assets/dusty-rules-gemini.css.
   Google refuses to sign in from browsers built into apps, so this icon
   uses Gemini signed out. accounts.google.com is left out on purpose: a
   "Sign in" tap opens the phone's browser, which won't sign the app in. */
public class GeminiActivity extends MainActivity {
 @Override String home() { return "https://gemini.google.com/app"; }
 @Override String siteName() { return "Dusty Gemini"; }
 @Override String rulesAsset() { return "dusty-rules-gemini.css"; }
 @Override String keyPrefix() { return "gemini."; }
 @Override String[] ruledHosts() { return new String[] { "gemini.google.com" }; }
 @Override String[] signInHosts() { return new String[0]; }
}
