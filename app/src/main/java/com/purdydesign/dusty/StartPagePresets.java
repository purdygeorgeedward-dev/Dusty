package com.purdydesign.dusty;

/** Official provider destinations. Selecting a preset only fills the URL field. */
final class StartPagePresets {
 static final class Page {
  final String label, url;
  Page(String label, String url) { this.label = label; this.url = url; }
 }

 private StartPagePresets() {}

 static Page[] forPrefix(String prefix) {
  if ("claude.".equals(prefix)) return CLAUDE.clone();
  if ("gemini.".equals(prefix)) return GEMINI.clone();
  return OPENAI.clone();
 }

 private static final Page[] OPENAI = {
  new Page("Codex", "https://chatgpt.com/codex"),
  new Page("Images", "https://chatgpt.com/images"),
  new Page("GPT Store", "https://chatgpt.com/gpts"),
  new Page("Library", "https://chatgpt.com/library")
 };

 private static final Page[] CLAUDE = {
  new Page("Claude Duet", "https://claude.ai/messages"),
  new Page("Projects", "https://claude.ai/projects"),
  new Page("Artifacts", "https://claude.ai/artifacts"),
  new Page("Claude Code", "https://claude.ai/code")
 };

 private static final Page[] GEMINI = {
  new Page("Skills", "https://gemini.google.com/skills"),
  new Page("Gemini Notebook (NotebookLM)", "https://notebook.google.com/"),
  new Page("Flow", "https://flow.google.com/"),
  new Page("Google AI Studio", "https://aistudio.google.com/")
 };
}
