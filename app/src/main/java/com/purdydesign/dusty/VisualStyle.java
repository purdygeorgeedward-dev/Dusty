package com.purdydesign.dusty;

import java.util.Locale;

/** Validates the native style controls before translating them to site-specific CSS. */
final class VisualStyle {
 static final String[] FONT_NAMES = {"Site default", "Sans serif", "Serif", "Monospace"};
 private static final String[] FONT_VALUES = {"", "sans-serif", "serif", "monospace"};
 private VisualStyle() {}

 static int zoom(String value) {
  try { return Math.max(50, Math.min(300, Integer.parseInt(value.trim()))); }
  catch (NumberFormatException e) { return 100; }
 }

 static String color(String value) {
  String hex = value.trim();
  if (hex.matches("#?[0-9a-fA-F]{6}"))
   return "#" + hex.replace("#", "").toUpperCase(Locale.ROOT);
  return "";
 }

 static int fontIndex(String font) {
  for (int i=0; i<FONT_VALUES.length; i++) if (FONT_VALUES[i].equals(font)) return i;
  return 0;
 }

 static String fontValue(int index) {
  return index >= 0 && index < FONT_VALUES.length ? FONT_VALUES[index] : "";
 }

 static String css(String prefix, String font, String text, String background) {
  String family = fontValue(fontIndex(font)), foreground = color(text), surface = color(background);
  if (family.isEmpty() && foreground.isEmpty() && surface.isEmpty()) return "";
  String chat, messages;
  if (prefix.equals("claude.")) {
   chat = "main, main [data-testid='chat-scroll-container']";
   messages = "[data-testid='user-message'], [data-testid='assistant-message'], .font-claude-response";
  } else if (prefix.equals("gemini.")) {
   chat = "main, #chat-history, .chat-history";
   messages = "user-query, model-response";
  } else if (prefix.isEmpty()) {
   chat = "main, #thread";
   messages = "[data-message-author-role]";
  } else return "";
  StringBuilder b = new StringBuilder("\n/* Dusty Visual Style */\n");
  if (!surface.isEmpty()) b.append(chat).append(" {background-color:").append(surface).append("!important;}\n");
  if (!family.isEmpty() || !foreground.isEmpty()) {
   b.append(":is(").append(messages).append("), :is(").append(messages)
    .append(") :is(p,li,blockquote,td,th,dd,dt,h1,h2,h3,h4,h5,h6) {");
   if (!family.isEmpty()) b.append("font-family:").append(family).append("!important;");
   if (!foreground.isEmpty()) b.append("color:").append(foreground).append("!important;");
   b.append("}\n");
  }
  return b.toString();
 }
}
