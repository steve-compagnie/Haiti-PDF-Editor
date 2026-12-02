package com.steveonlydope.devoirredaction;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.content.Intent;
import android.net.Uri;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.os.Environment;
import android.widget.Toast;
import android.util.Base64;
import java.io.OutputStream;

public class MainActivity extends Activity {
 private WebView webView;
 private ValueCallback<Uri[]> fileCallback;
 private static final int FILE_PICKER=1001;
 @Override public void onCreate(Bundle b) {
  super.onCreate(b);
  webView=new WebView(this); setContentView(webView);
  WebSettings s=webView.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
  s.setAllowFileAccess(true); s.setAllowContentAccess(true);
  webView.setWebViewClient(new WebViewClient());
  webView.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p){
    if(fileCallback!=null) fileCallback.onReceiveValue(null);
    fileCallback=cb;
    try { startActivityForResult(p.createIntent(),FILE_PICKER); }
    catch(Exception e){fileCallback=null; Toast.makeText(MainActivity.this,"Impossible d’ouvrir les fichiers",Toast.LENGTH_SHORT).show();return false;}
    return true;
   }
  });
  webView.addJavascriptInterface(new DownloadBridge(),"AndroidDownload");
  webView.loadUrl("file:///android_asset/index.html");
 }
 public class DownloadBridge {
  @JavascriptInterface public void saveFile(String name,String base64,String mime){
   runOnUiThread(()->{try{
    byte[] bytes=Base64.decode(base64,Base64.DEFAULT);
    ContentValues v=new ContentValues();
    v.put(MediaStore.Downloads.DISPLAY_NAME,name.replaceAll("[\\\\/:*?\\\"<>|]","_"));
    v.put(MediaStore.Downloads.MIME_TYPE,mime==null?"application/octet-stream":mime);
    v.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS);
    Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
    if(uri==null) throw new Exception("Création du fichier impossible");
    try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(bytes);}
    Toast.makeText(MainActivity.this,"Enregistré dans Téléchargements",Toast.LENGTH_LONG).show();
   }catch(Exception e){Toast.makeText(MainActivity.this,"Erreur d’export : "+e.getMessage(),Toast.LENGTH_LONG).show();}});
  }
 }
 @Override protected void onActivityResult(int r,int c,Intent d){
  super.onActivityResult(r,c,d);
  if(r==FILE_PICKER&&fileCallback!=null){
   Uri[] result=(c==RESULT_OK&&d!=null)?WebChromeClient.FileChooserParams.parseResult(c,d):null;
   fileCallback.onReceiveValue(result); fileCallback=null;
  }
 }
 @Override public void onBackPressed(){if(webView!=null&&webView.canGoBack())webView.goBack();else super.onBackPressed();}
}
