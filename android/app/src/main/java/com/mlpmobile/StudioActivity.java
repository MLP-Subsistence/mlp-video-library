package com.mlpmobile;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;

/** An isolated in-app browser, matching iOS's Educator Studio sheet. */
public class StudioActivity extends Activity {
    private WebView web;private TextView status;private ValueCallback<Uri[]> upload;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::goBack);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xFFFFFFFF);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}
            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;
        });
        setContentView(root);root.requestApplyInsets();
        LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this);back.setText("‹");back.setContentDescription("Back");back.setOnClickListener(v->{if(web.canGoBack())web.goBack();else finish();});toolbar.addView(back);
        TextView title=new TextView(this);title.setText("Educator Studio");title.setTextColor(0xFF1C1C1E);title.setTextSize(18);toolbar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button close=new Button(this);close.setText("×");close.setContentDescription("Close Studio");close.setOnClickListener(v->finish());toolbar.addView(close);root.addView(toolbar);
        status=new TextView(this);status.setPadding(16,8,16,8);status.setTextColor(0xFFA64026);status.setText("Loading…");root.addView(status);
        Button retry=new Button(this);retry.setText("Retry");retry.setVisibility(View.GONE);retry.setOnClickListener(v->{retry.setVisibility(View.GONE);status.setText("Loading…");web.reload();});root.addView(retry);
        web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
                Uri uri=request.getUrl();String host=uri.getHost();String scheme=uri.getScheme();
                if("https".equals(scheme)&&("marketplaceliteracyapp.org".equals(host)||"www.marketplaceliteracyapp.org".equals(host)))return false;
                if(request.isForMainFrame()&&(Catalog.safeHTTPS(uri.toString())||"mailto".equals(scheme)||"tel".equals(scheme))){try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException ignored){Toast.makeText(StudioActivity.this,"No app available for this link",Toast.LENGTH_SHORT).show();}}
                return true;
            }
            @Override public void onPageFinished(WebView v,String url){status.setText("");status.setVisibility(View.GONE);}
            @Override public void onReceivedError(WebView v,WebResourceRequest request,WebResourceError error){if(request.isForMainFrame()){status.setVisibility(View.VISIBLE);status.setText("Connect to the internet to open Educator Studio.");retry.setVisibility(View.VISIBLE);}}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(upload!=null)upload.onReceiveValue(null);upload=callback;
                try{startActivityForResult(params.createIntent(),10);}catch(ActivityNotFoundException e){upload.onReceiveValue(null);upload=null;return false;}return true;
            }
        });
        if(saved==null||web.restoreState(saved)==null)web.loadUrl("https://marketplaceliteracyapp.org/studio");
    }
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);web.saveState(state);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==10&&upload!=null){upload.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));upload=null;}}
    private void goBack(){if(web.canGoBack())web.goBack();else finish();}
    // API-33+ gestures are registered above; retain the older-device callback.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation") @Override public void onBackPressed(){goBack();}
    @Override protected void onPause(){if(web!=null)web.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
    @Override protected void onDestroy(){if(upload!=null)upload.onReceiveValue(null);if(web!=null){web.stopLoading();web.destroy();}super.onDestroy();}
}
