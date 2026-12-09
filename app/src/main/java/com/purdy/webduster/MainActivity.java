package com.purdy.webduster;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.widget.*;
import android.view.*;
public class MainActivity extends Activity {
 WebView web; ValueCallback<Uri[]> upload; boolean clean;
 boolean trusted(Uri u) { String h=u.getHost(); return "https".equals(u.getScheme()) && h!=null && (h.equals("chatgpt.com") || h.endsWith(".chatgpt.com") || h.equals("auth.openai.com") || h.equals("auth0.openai.com")); }
 void filter() {
 if(web.getUrl()==null || !"chatgpt.com".equals(Uri.parse(web.getUrl()).getHost())) return;
 web.evaluateJavascript("(function(){let s=document.getElementById('webduster-style');if(s)s.remove();"+(clean?"s=document.createElement('style');s.id='webduster-style';s.textContent='[data-testid=\\\"suggestion-card\\\"], [data-testid=\\\"suggested-prompts\\\"], [data-testid=\\\"upgrade-button\\\"], [data-testid=\\\"composer-suggestions\\\"] {display:none!important}';document.head.appendChild(s);":"")+"})()",null);
 }
 @Override public void onCreate(Bundle state) {
 super.onCreate(state); clean=getPreferences(0).getBoolean("clean",true);
 LinearLayout root=new LinearLayout(this);root.setOrientation(1);
 root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets unused=null; if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());v.setPadding(b.left,b.top,b.right,b.bottom);}else{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());}return i;});
 LinearLayout bar=new LinearLayout(this);
 Button home=new Button(this);home.setText("Home");home.setOnClickListener(v->web.loadUrl("https://chatgpt.com/"));bar.addView(home);
 Button reload=new Button(this);reload.setText("Reload");reload.setOnClickListener(v->web.reload());bar.addView(reload);
 Button toggle=new Button(this);toggle.setText(clean?"Clean: ON":"Clean: OFF");toggle.setOnClickListener(v->{clean=!clean;getPreferences(0).edit().putBoolean("clean",clean).apply();toggle.setText(clean?"Clean: ON":"Clean: OFF");filter();});bar.addView(toggle);
 root.addView(bar);web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
 web.setWebViewClient(new WebViewClient(){
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(!r.isForMainFrame())return false;Uri u=r.getUrl();if(trusted(u))return false;if("https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(MainActivity.this,"No browser available",0).show();}return true;}
 @Override public void onPageFinished(WebView v,String url){filter();CookieManager.getInstance().flush();}
 });
 web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){if(upload!=null)upload.onReceiveValue(null);upload=cb;try{startActivityForResult(p.createIntent(),7);return true;}catch(Exception e){upload.onReceiveValue(null);upload=null;return false;}}});
 web.setDownloadListener((url,ua,cd,mime,len)->{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())){Toast.makeText(this,"This download type is not supported",0).show();return;}try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){Toast.makeText(this,"No browser available",0).show();}});
 if(state==null || web.restoreState(state)==null)web.loadUrl("https://chatgpt.com/");
 }
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==7 && upload!=null){upload.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,data));upload=null;}}
 @Override protected void onSaveInstanceState(Bundle b){web.saveState(b);super.onSaveInstanceState(b);}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}
