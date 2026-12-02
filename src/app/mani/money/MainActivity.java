package app.mani.money;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONObject;

public class MainActivity extends Activity {
  private WebView web;
  private TextToSpeech tts;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    web.setWebChromeClient(new WebChromeClient());
    web.addJavascriptInterface(new Bridge(), "Android");
    tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() { public void onInit(int st) { } });
    web.loadUrl("file:///android_asset/index.html");
  }

  void js(final String code) {
    runOnUiThread(new Runnable() { public void run() { web.evaluateJavascript(code, null); } });
  }

  @Override protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 11 && rs == RESULT_OK && d != null) {
      ArrayList<String> r = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      if (r != null && !r.isEmpty()) js("window.onVoice(" + JSONObject.quote(r.get(0)) + ")");
    }
  }

  @Override protected void onDestroy() {
    if (tts != null) tts.shutdown();
    super.onDestroy();
  }

  class Bridge {
    @JavascriptInterface public void fetchRate() {
      new Thread(new Runnable() { public void run() {
        double r = 0;
        String src = "";
        String[] u = {
          "https://open.er-api.com/v6/latest/SAR",
          "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/sar.json"
        };
        for (int i = 0; i < u.length && r <= 0; i++) {
          try {
            HttpURLConnection c = (HttpURLConnection) new URL(u[i]).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String ln;
            while ((ln = br.readLine()) != null) sb.append(ln);
            br.close();
            JSONObject j = new JSONObject(sb.toString());
            r = i == 0 ? j.getJSONObject("rates").getDouble("INR") : j.getJSONObject("sar").getDouble("inr");
            src = i == 0 ? "open.er-api.com" : "currency-api";
          } catch (Exception e) {
            r = 0;
          }
        }
        js("window.onRate(" + r + ",'" + src + "')");
      } }).start();
    }

    @JavascriptInterface public void listen(final String lang) {
      runOnUiThread(new Runnable() { public void run() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say the amount and item, like tea 20");
        try {
          startActivityForResult(i, 11);
        } catch (ActivityNotFoundException e) {
          Toast.makeText(MainActivity.this, "Voice input is not available on this phone.", Toast.LENGTH_LONG).show();
        }
      } });
    }

    @JavascriptInterface public void speak(final String text, final String lang) {
      runOnUiThread(new Runnable() { public void run() {
        try {
          Locale l = lang != null && lang.startsWith("ta") ? new Locale("ta", "IN") : new Locale("en", "IN");
          int r = tts.setLanguage(l);
          if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(MainActivity.this, "That voice is not installed, using the default voice.", Toast.LENGTH_LONG).show();
            tts.setLanguage(Locale.getDefault());
          }
          tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mm");
        } catch (Exception e) { }
      } });
    }

    @JavascriptInterface public void share(final String text) {
      runOnUiThread(new Runnable() { public void run() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, "Share backup"));
      } });
    }

    @JavascriptInterface public boolean reminderOn() {
      return getSharedPreferences("mm", 0).getBoolean("rem", false);
    }

    @JavascriptInterface public void setReminder(final boolean on) {
      runOnUiThread(new Runnable() { public void run() {
        getSharedPreferences("mm", 0).edit().putBoolean("rem", on).apply();
        if (on) {
          if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, 5);
          }
          Reminder.schedule(MainActivity.this);
        } else {
          Reminder.cancel(MainActivity.this);
        }
        js("window.onRem(" + on + ")");
      } });
    }
  }
}
