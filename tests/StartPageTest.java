package com.purdydesign.dusty;
final class StartPageTest {
 public static void main(String[] args) {
  String dot = "https://chatgpt.com/dots?id=example#reply";
  if (!dot.equals(StartPage.validate("  " + dot + "  "))) throw new AssertionError("Deep link is preserved");
  if (!"".equals(StartPage.validate("  "))) throw new AssertionError("Blank restores default");
  for (String value : new String[]{"http://example.com", "javascript:alert(1)", "https://", "//example.org",
    "https://chatgpt.com@evil.example/", "https://example.com:65536/", "https://example.com:0/",
    "https://example.com\\@chatgpt.com/", "https://example.com/one two", "file:///tmp/a"}) {
   if (StartPage.validate(value) != null) throw new AssertionError(value);
  }
  if (!StartPage.sameOrigin(dot, "https://CHATGPT.COM:443/codex")) throw new AssertionError("HTTPS default port");
  if (StartPage.sameOrigin(dot, "https://chatgpt.com:444/") ||
      StartPage.sameOrigin(dot, "https://sub.chatgpt.com/") ||
      StartPage.sameOrigin(dot, "http://chatgpt.com/") ||
      StartPage.sameOrigin(dot, "https://chatgpt.com.evil.example/") ||
      StartPage.sameOrigin("", dot)) throw new AssertionError("Origin escaped");
  System.out.println("Start Page deep link and HTTPS origin checks passed.");
 }
}
