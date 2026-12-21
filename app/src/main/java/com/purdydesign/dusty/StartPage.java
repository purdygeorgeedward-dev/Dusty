package com.purdydesign.dusty;

import java.net.URI;

/** A user-selected launch URL does not broaden the built-in script host list. */
final class StartPage {
 private StartPage() {}

 static String validate(String input) {
  String candidate = input.trim();
  if (candidate.isEmpty()) return "";
  URI uri = https(candidate);
  return uri == null ? null : uri.toASCIIString();
 }

 static boolean sameOrigin(String start, String next) {
  URI a = https(start);
  URI b = https(next);
  return a != null && b != null && a.getHost().equalsIgnoreCase(b.getHost())
   && port(a) == port(b);
 }

 private static int port(URI u) { return u.getPort() == -1 ? 443 : u.getPort(); }

 private static URI https(String value) {
  try {
   URI uri = new URI(value);
   if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null
       || uri.getPort() == 0 || uri.getPort() > 65535) return null;
   return uri;
  } catch (java.net.URISyntaxException e) { return null; }
 }
}
