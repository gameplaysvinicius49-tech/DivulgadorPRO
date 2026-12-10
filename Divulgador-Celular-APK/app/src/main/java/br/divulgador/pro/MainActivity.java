package br.divulgador.pro;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class MainActivity extends Activity {
  private WebView web;
  private ValueCallback<Uri[]> files;
  private AlertDialog dialog;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.setFitsSystemWindows(true);
    setContentView(web);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        String host = Uri.parse(saved()).getHost();
        if (host != null && host.equals(r.getUrl().getHost())) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) {}
        return true;
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
        if (r.isForMainFrame()) offline();
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (files != null) files.onReceiveValue(null);
        files = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, 1);
        return true;
      }
    });
    if (saved().isEmpty()) scan(); else web.loadUrl(saved());
  }

  private String saved() { return getPreferences(MODE_PRIVATE).getString("url", ""); }

  private void scan() {
    IntentIntegrator s = new IntentIntegrator(this);
    s.setPrompt("Aponte para o QR Code na aba Conexões do PC");
    s.setBeepEnabled(false);
    s.setOrientationLocked(false);
    s.initiateScan();
  }

  private void offline() {
    if (isFinishing() || (dialog != null && dialog.isShowing())) return;
    dialog = new AlertDialog.Builder(this).setTitle("PC não encontrado")
      .setMessage("Deixe o Divulgador aberto no PC e o celular no mesmo Wi-Fi.")
      .setPositiveButton("Tentar de novo", (d, w) -> web.loadUrl(saved()))
      .setNegativeButton("Escanear QR Code", (d, w) -> scan())
      .setCancelable(false).show();
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 1) {
      Uri[] out = null;
      if (res == RESULT_OK && data != null) {
        if (data.getClipData() != null) {
          out = new Uri[data.getClipData().getItemCount()];
          for (int i = 0; i < out.length; i++) out[i] = data.getClipData().getItemAt(i).getUri();
        } else if (data.getData() != null) out = new Uri[]{data.getData()};
      }
      if (files != null) files.onReceiveValue(out);
      files = null;
      return;
    }
    IntentResult q = IntentIntegrator.parseActivityResult(req, res, data);
    String t = q == null ? null : q.getContents();
    if (t != null && t.startsWith("http://") && t.contains("/__qr?k=")) {
      getPreferences(MODE_PRIVATE).edit().putString("url", t).apply();
      web.loadUrl(t);
    } else if (saved().isEmpty()) offline();
  }
}
