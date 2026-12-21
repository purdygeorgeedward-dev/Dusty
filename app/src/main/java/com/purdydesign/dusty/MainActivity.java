package com.purdydesign.dusty;
// package com.purdy.webduster; // WebDuster name, Dec 9, 2026
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import org.json.JSONArray;
import org.json.JSONObject;

/*
 * Dusty: a plain WebView for chatgpt.com. The other icons (Claude Duet,
 * Claude, Gemini) are small subclasses below that change the page and rules.
 * What gets hidden or switched off lives in app/src/main/assets/dusty-rules.css.
 * Settings: long-press the Dusty icon and pick "Settings".
 */
public class MainActivity extends Activity {
 static final String HOME = "https://chatgpt.com/";

 /* Per-site parts. ClaudeDuetActivity, ClaudeActivity and GeminiActivity
    override these, so each launcher icon gets its own page, rules file and
    switches. The ChatGPT icon keeps its old settings keys (empty prefix). */
 String home() { return HOME; }
 String siteName() { return "Dusty"; }
 String rulesAsset() { return "dusty-rules.css"; }
 String keyPrefix() { return ""; }
 /* Pages the rules apply to. */
 String[] ruledHosts() { return new String[] { "chatgpt.com" }; }
 /* Extra pages that stay inside the app (sign-in), without rules. */
 String[] signInHosts() { return new String[] { "auth.openai.com", "auth0.openai.com" }; }
 static boolean hostIn(String h, String[] list) { if (h == null) return false; for (String d : list) if (h.equals(d) || h.endsWith("." + d)) return true; return false; }
 static final String ACTION_SETTINGS = "com.purdydesign.dusty.SETTINGS";

 WebView web; ValueCallback<Uri[]> upload;
 // boolean clean; // WebDuster "Clean: ON/OFF" switch, replaced by per-rule switches in Settings

 // WebDuster filters, Dec 9, 2026. Now commented-out blocks at the end of dusty-rules.css.
 // final String[] filterNames={"Suggestion cards","Suggested prompts","Upgrade buttons","Composer suggestions"};
 // final String[] filterIds={"suggestion-card","suggested-prompts","upgrade-button","composer-suggestions"};

 // ---- Rules file -----------------------------------------------------------
 static class Rule { String id, name; boolean defaultOn; String[] flags = new String[0]; String body; List<String> hideTexts = new ArrayList<>(); }
 static final Pattern TOGGLE = Pattern.compile(
  "/\\*\\s*@toggle\\s+([A-Za-z0-9-]+)\\s*\\|\\s*([^|*]*?)\\s*\\|\\s*(on|off)\\s*(?:\\|\\s*js=([A-Za-z0-9,-]+)\\s*)?\\*/(.*?)/\\*\\s*@end\\s*\\*/",
  Pattern.DOTALL);
 static final Pattern HIDE_TEXT = Pattern.compile("/\\*\\s*@hide-button-text\\s+(.+?)\\s*\\*/");

 String rulesFile = "", engine = "";
 List<Rule> rules = new ArrayList<>();
 List<String> alwaysOn = new ArrayList<>();

 String asset(String name) {
  try (InputStream in = getAssets().open(name)) {
   ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
   while ((n = in.read(b)) > 0) out.write(b, 0, n);
   return out.toString("UTF-8");
  } catch (IOException e) { return ""; }
 }

 void loadRules() {
  // rulesFile = asset("dusty-rules.css"); (one site only, Dec 12, 2026)
  rulesFile = asset(rulesAsset()); engine = asset("dusty-engine.js");
  rules.clear(); alwaysOn.clear();
  Matcher m = TOGGLE.matcher(rulesFile); int last = 0;
  while (m.find()) {
   alwaysOn.add(rulesFile.substring(last, m.start())); last = m.end();
   Rule r = new Rule(); r.id = m.group(1); r.name = m.group(2).trim(); r.defaultOn = "on".equals(m.group(3));
   if (m.group(4) != null) r.flags = m.group(4).split(",");
   r.body = m.group(5);
   Matcher t = HIDE_TEXT.matcher(r.body); while (t.find()) r.hideTexts.add(t.group(1));
   rules.add(r);
  }
  alwaysOn.add(rulesFile.substring(last));
 }

 SharedPreferences prefs() { return getSharedPreferences("dusty", 0); }
 // boolean isOn(Rule r) { return prefs().getBoolean("rule." + r.id, r.defaultOn); } (one site only, Dec 12, 2026)
 boolean isOn(Rule r) { return prefs().getBoolean(keyPrefix() + "rule." + r.id, r.defaultOn); }

 private String activeStartPage = "";
 private String startPageKey() { return "start_page." + getClass().getSimpleName(); }
 private String savedStartPage() {
  String validated = StartPage.validate(prefs().getString(startPageKey(), ""));
  return validated == null ? "" : validated;
 }
 private void openStartPage() {
  activeStartPage = savedStartPage();
  web.loadUrl(activeStartPage.isEmpty() ? home() : activeStartPage);
 }
 private void editStartPage() {
  LinearLayout box = new LinearLayout(this);
  box.setOrientation(LinearLayout.VERTICAL);
  int margin = (int) (20 * getResources().getDisplayMetrics().density);
  box.setPadding(margin, 0, margin, 0);
  EditText input = field(box, "URL", startPageKey(), home(),
   android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
  input.setSingleLine(true);
  Button presets = new Button(this);
  presets.setText("Presets");
  box.addView(presets, new LinearLayout.LayoutParams(-2, -2));
  presets.setOnClickListener(v -> {
   StartPagePresets.Page[] pages = StartPagePresets.forPrefix(keyPrefix());
   String[] labels = new String[pages.length];
   for (int i = 0; i < pages.length; i++) labels[i] = pages[i].label;
   new AlertDialog.Builder(this).setTitle("Start Page Presets")
    .setItems(labels, (d, index) -> {
     input.setError(null);
     input.setText(pages[index].url);
     input.setSelection(input.length());
    }).setNegativeButton("Cancel", null).show();
  });
  AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Start Page").setView(box)
   .setNegativeButton("Cancel", null).setNeutralButton("Use Default", (d, w) -> {
    prefs().edit().remove(startPageKey()).apply();
    Toast.makeText(this, "Default restored for next launch", Toast.LENGTH_SHORT).show();
   }).setPositiveButton("Save", null).show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
   String validated = StartPage.validate(input.getText().toString());
   if (validated == null) {
    input.setError("Enter a full https:// address");
    return;
   }
   if (validated.isEmpty()) prefs().edit().remove(startPageKey()).apply();
   else prefs().edit().putString(startPageKey(), validated).apply();
   dialog.dismiss();
   Toast.makeText(this, "Start page saved for next launch", Toast.LENGTH_SHORT).show();
  });
 }

 void settings(){
  String[] names = new String[rules.size()]; boolean[] selected = new boolean[rules.size()];
  for (int i = 0; i < rules.size(); i++) { names[i] = rules.get(i).name; selected[i] = isOn(rules.get(i)); }
  // new AlertDialog.Builder(this).setTitle("Dusty settings") (one site only, Dec 12, 2026)
  Button startPage = new Button(this);
  startPage.setText("Start Page");
  LinearLayout startPageRow = new LinearLayout(this);
  startPageRow.addView(startPage, new LinearLayout.LayoutParams(-2, -2));
  AlertDialog settingsDialog = new AlertDialog.Builder(this).setTitle(siteName() + " settings")
   .setView(startPageRow)
   .setMultiChoiceItems(names, selected, (d, i, checked) -> selected[i] = checked)
   .setNegativeButton("Cancel", null)
   .setPositiveButton("Apply", (d, w) -> {
    SharedPreferences.Editor e = prefs().edit();
    // for (int i = 0; i < rules.size(); i++) e.putBoolean("rule." + rules.get(i).id, selected[i]); (one site only, Dec 12, 2026)
    for (int i = 0; i < rules.size(); i++) e.putBoolean(keyPrefix() + "rule." + rules.get(i).id, selected[i]);
    e.apply(); filter();
   })
   .setNeutralButton("Visual Style", (d, w) -> new VisualStyleDialog(this).show()).show();
  startPage.setOnClickListener(v -> { settingsDialog.dismiss(); editStartPage(); });
 }

 // ---- Text settings (line spacing, size, letter spacing, your own CSS) ----
 // Empty box = leave the page's own value. Applied on top of the rules file.
 static final String TEXT_TARGETS = "p, li, blockquote, td, th, dd, dt, .markdown, .whitespace-pre-wrap, #prompt-textarea, [contenteditable=\"true\"]";
 String typographyCss() {
  String prefix = keyPrefix();
  StringBuilder c = new StringBuilder(VisualStyle.css(prefix,
   prefs().getString(prefix + "visual.font", ""),
   prefs().getString(prefix + "visual.text", ""),
   prefs().getString(prefix + "visual.background", "")));
  String lh = prefs().getString("text.lineHeight", "").trim();
  String ls = prefs().getString("text.letterSpacing", "").trim();
  if (!lh.isEmpty() || !ls.isEmpty()) {
   c.append("\n/* Dusty text settings */\n").append(TEXT_TARGETS).append(" {");
   if (!lh.isEmpty()) c.append(" line-height: ").append(lh).append(" !important;");
   if (!ls.isEmpty()) c.append(" letter-spacing: ").append(ls).append("em !important;");
   c.append(" }\n");
  }
  // String mine = prefs().getString("text.myCss", ""); (one site only, Dec 12, 2026)
  String mine = prefs().getString(keyPrefix() + "text.myCss", "");
  if (!mine.trim().isEmpty()) c.append("\n/* My CSS (from Dusty settings) */\n").append(mine).append("\n");
  return c.toString();
 }
 int visualTextZoom() {
  return VisualStyle.zoom(prefs().getString(keyPrefix() + "visual.size",
   prefs().getString("text.size", "100")));
 }
 void applyTextZoom() {
  if (web != null) web.getSettings().setTextZoom(visualTextZoom());
 }
 EditText field(LinearLayout box, String label, String key, String hint, int inputType) {
  TextView t = new TextView(this); t.setText(label); t.setTextSize(18); box.addView(t);
  EditText e = new EditText(this); e.setText(prefs().getString(key, "")); e.setHint(hint); e.setInputType(inputType); e.setTextSize(18); box.addView(e);
  return e;
 }
 void advancedTextSettings() {
  LinearLayout box = new LinearLayout(this); box.setOrientation(1); int pad = (int) (20 * getResources().getDisplayMetrics().density); box.setPadding(pad, pad / 2, pad, 0);
  int num = android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED;
  EditText lh = field(box, "Line spacing (e.g. 1.8)", "text.lineHeight", "page default", num);
  EditText ls = field(box, "Letter spacing, em (e.g. 0.02)", "text.letterSpacing", "page default", num);
  // My CSS is kept per site, since each site needs its own selectors. Line spacing, size and letter spacing are shared by all Dusty icons.
  EditText mine = field(box, "My CSS for this site (like Stylus)", keyPrefix() + "text.myCss", "e.g. .markdown { max-width: 100% !important; }", android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  mine.setMinLines(4); mine.setGravity(Gravity.TOP); mine.setTypeface(android.graphics.Typeface.MONOSPACE);
  ScrollView scroll = new ScrollView(this); scroll.addView(box);
  new AlertDialog.Builder(this).setTitle("Advanced").setView(scroll)
   .setNegativeButton("Cancel", null)
   .setPositiveButton("Apply", (d, w) -> {
    prefs().edit().putString("text.lineHeight", lh.getText().toString())
     .putString("text.letterSpacing", ls.getText().toString()).putString(keyPrefix() + "text.myCss", mine.getText().toString()).apply();
    applyTextZoom(); filter();
   }).show();
 }
 // WebDuster settings dialog, Dec 9, 2026:
 // void settings(){
 // boolean[] selected=new boolean[filterIds.length];
 // for(int i=0;i<selected.length;i++)selected[i]=getPreferences(0).getBoolean(filterIds[i],true);
 // new AlertDialog.Builder(this).setTitle("Filtering options").setMultiChoiceItems(filterNames,selected,(d,i,checked)->selected[i]=checked).setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->{SharedPreferences.Editor e=getPreferences(0).edit();for(int i=0;i<selected.length;i++)e.putBoolean(filterIds[i],selected[i]);e.apply();filter();}).show();
 // }

 // ChatGPT-only versions (Dec 12, 2026):
 // boolean trusted(Uri u) { String h=u.getHost(); return "https".equals(u.getScheme()) && h!=null && (h.equals("chatgpt.com") || h.endsWith(".chatgpt.com") || h.equals("auth.openai.com") || h.equals("auth0.openai.com")); }
 // boolean ruled(String url) { if (url == null) return false; String h = Uri.parse(url).getHost(); return h != null && (h.equals("chatgpt.com") || h.endsWith(".chatgpt.com")); }
 boolean trusted(Uri u) { String h = u.getHost(); return "https".equals(u.getScheme()) && (hostIn(h, ruledHosts()) || hostIn(h, signInHosts())); }
 boolean ruled(String url) { if (url == null) return false; return hostIn(Uri.parse(url).getHost(), ruledHosts()); }

 void filter() {
  if (web == null || !ruled(web.getUrl())) return;
  StringBuilder css = new StringBuilder(); JSONArray flags = new JSONArray(); JSONArray texts = new JSONArray();
  for (String s : alwaysOn) css.append(s);
  for (Rule r : rules) if (isOn(r)) {
   css.append(r.body);
   for (String f : r.flags) flags.put(f.trim());
   for (String t : r.hideTexts) texts.put(t);
  }
  css.append(typographyCss());
  web.evaluateJavascript("window.__dustyCss=" + JSONObject.quote(css.toString()) + ";window.__dustyFlags=" + flags + ";window.__dustyHideTexts=" + texts + ";" + engine, null);
 }
 // WebDuster filter(), Dec 9, 2026:
 // void filter() {
 // if(web.getUrl()==null || !"chatgpt.com".equals(Uri.parse(web.getUrl()).getHost())) return;
 // StringBuilder css=new StringBuilder();
 // if(clean)for(String id:filterIds)if(getPreferences(0).getBoolean(id,true))css.append("[data-testid='").append(id).append("']{display:none!important}");
 // web.evaluateJavascript("(function(){let s=document.getElementById('webduster-style');if(s)s.remove();if(!document.head)return;s=document.createElement('style');s.id='webduster-style';s.textContent="+org.json.JSONObject.quote(css.toString())+";document.head.appendChild(s);})()",null);
 // }

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  // clean=getPreferences(0).getBoolean("clean",true);
  loadRules();
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);
  root.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());v.setPadding(b.left,b.top,b.right,b.bottom);}else{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());}return i;});
  // WebDuster button bar (Home, Reload, Clean, Settings), Dec 9, 2026. Removed to keep Dusty plain;
  // Settings is now on the app icon's long-press menu.
  // LinearLayout bar=new LinearLayout(this);
  // Button home=new Button(this);home.setText("Home");home.setOnClickListener(v->web.loadUrl("https://chatgpt.com/"));bar.addView(home);
  // Button reload=new Button(this);reload.setText("Reload");reload.setOnClickListener(v->web.reload());bar.addView(reload);
  // Button toggle=new Button(this);toggle.setText(clean?"Clean: ON":"Clean: OFF");toggle.setOnClickListener(v->{clean=!clean;getPreferences(0).edit().putBoolean("clean",clean).apply();toggle.setText(clean?"Clean: ON":"Clean: OFF");filter();});bar.addView(toggle);
  // Button settingsButton=new Button(this);settingsButton.setText("Settings");settingsButton.setOnClickListener(v->settings());bar.addView(settingsButton,new LinearLayout.LayoutParams(0,-2,1));
  // root.addView(bar);
  web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  s.setMediaPlaybackRequiresUserGesture(true);
  applyTextZoom();
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(!r.isForMainFrame())return false;Uri u=r.getUrl();if(trusted(u) || StartPage.sameOrigin(activeStartPage, u.toString()))return false;if("https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(getApplicationContext(),"No browser available",0).show();}return true;}
   // Rules go in as early as possible, then again when the page is drawn and when it finishes,
   // so effects are off before they show. The page script re-adds them if the page removes them.
   @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){filter();}
   @Override public void onPageCommitVisible(WebView v,String url){filter();}
   @Override public void onPageFinished(WebView v,String url){filter();CookieManager.getInstance().flush();}
  });
  web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(upload!=null)upload.onReceiveValue(null);upload=cb;try{startActivityForResult(p.createIntent(),7);return true;}catch(Exception e){upload.onReceiveValue(null);upload=null;return false;}}});
  web.setDownloadListener((url,ua,cd,mime,len)->{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())){Toast.makeText(this,"This download type is not supported",0).show();return;}try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(this,"No browser available",0).show();}});
  // if(state==null || web.restoreState(state)==null)web.loadUrl(HOME); (one site only, Dec 12, 2026)
  activeStartPage = savedStartPage();
  if (state == null || !activeStartPage.equals(state.getString("activeStartPage", ""))
      || web.restoreState(state) == null) openStartPage();
  if(ACTION_SETTINGS.equals(getIntent().getAction()))settings();
 }
 @Override protected void onNewIntent(Intent intent) {
  super.onNewIntent(intent); setIntent(intent);
  if (ACTION_SETTINGS.equals(intent.getAction())) settings();
  else if (Intent.ACTION_MAIN.equals(intent.getAction()) && !activeStartPage.equals(savedStartPage())) openStartPage();
 }
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==7 && upload!=null){upload.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,data));upload=null;}}
 @Override protected void onPause(){super.onPause();CookieManager.getInstance().flush();}
 @Override protected void onSaveInstanceState(Bundle b){b.putString("activeStartPage", activeStartPage);web.saveState(b);super.onSaveInstanceState(b);}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}
