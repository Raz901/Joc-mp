package ro.raz.duo;
import android.app.*;import android.os.*;import android.webkit.*;
public class Main extends Activity{
 WebView w;
 public void onCreate(Bundle b){super.onCreate(b);w=new WebView(this);setContentView(w);w.setWebChromeClient(new WebChromeClient());w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);w.getSettings().setBlockNetworkLoads(true);w.loadUrl("file:///android_asset/index.html");}
 public void onBackPressed(){w.loadUrl("javascript:window.duoBack()");}
}
