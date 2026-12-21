package com.purdydesign.dusty;

final class StartPagePresetsTest {
 public static void main(String[] args) {
  java.util.Set<String> urls = new java.util.HashSet<>();
  String[] keys = {"", "claude.", "gemini."};
  String[][] expected = {
   {"Codex", "Images", "GPT Store", "Library"},
   {"Claude Duet", "Projects", "Artifacts", "Claude Code"},
   {"Skills", "Gemini Notebook (NotebookLM)", "Flow", "Google AI Studio"}
  };
  for (int i = 0; i < keys.length; i++) {
   StartPagePresets.Page[] pages = StartPagePresets.forPrefix(keys[i]);
   if (pages.length != expected[i].length) throw new AssertionError(keys[i]);
   for (int j = 0; j < pages.length; j++) {
    StartPagePresets.Page page = pages[j];
    if (!page.label.equals(expected[i][j]) ||
     !page.url.equals(StartPage.validate(page.url)) ||
     !urls.add(page.url)) throw new AssertionError(page.label);
   }
   pages[0] = null;
   if (StartPagePresets.forPrefix(keys[i])[0] == null) throw new AssertionError("Preset mutated");
  }
  System.out.println(urls.size() + " official HTTPS presets passed.");
 }
}
