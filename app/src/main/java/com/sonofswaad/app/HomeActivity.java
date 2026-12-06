package com.sonofswaad.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class HomeActivity extends Activity {
    private WebView webView;
    private double lastLat = 0.0;
    private double lastLng = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                }, 1001);
            }
        }
        startGPS();

        webView = new WebView(this);
        setContentView(webView);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setDatabaseEnabled(true);

        webView.addJavascriptInterface(new GpsBridge(), "AndroidNativeGPS");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                String script = "javascript:(function(){"
                    + "var o=window.getLocation;"
                    + "window.getLocation=function(){"
                    + "if(window.AndroidNativeGPS){"
                    + "var c=AndroidNativeGPS.getCoords();"
                    + "if(c&&c.indexOf(',')>0){"
                    + "var p=c.split(',');"
                    + "userLocationLink='https://google.com[0]+','+p[1];"
                    + "var b=document.getElementById('locBtn');"
                    + "var st=document.getElementById('locStatus');"
                    + "if(b){b.classList.add('saved');b.innerText='✅ Location Attached';}"
                    + "if(st){st.style.color='#81c784';st.innerText='✅ Exact GPS Pin Attached!';}"
                    + "return;}}"
                    + "if(o)o();};})();";
                view.loadUrl(script);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String u = req.getUrl().toString();
                if (u.startsWith("whatsapp:") || u.startsWith("tel:") || u.startsWith("upi:") || u.contains("wa.me") || u.contains("https://google.com")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
                        return true;
                    } catch (Exception e) {
                        return false;
                    }
                }
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
                cb.invoke(origin, true, false);
            }
        });

     String siteUrl = "https://" + "sameerkh0.github.io" + "/Yaarri-cafe-restaurant-/" + "index.html";
        webView.loadUrl(siteUrl);
        
    }

    public class GpsBridge {
        @JavascriptInterface
        public String getCoords() {
            startGPS();
            if (lastLat != 0.0 && lastLng != 0.0) {
                return lastLat + "," + lastLng;
            }
            return "";
        }
    }

    private void startGPS() {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            Location l = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (l == null) l = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (l == null) l = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            if (l != null) {
                lastLat = l.getLatitude();
                lastLng = l.getLongitude();
            }
            LocationListener ll = new LocationListener() {
                public void onLocationChanged(Location loc) {
                    if (loc != null) {
                        lastLat = loc.getLatitude();
                        lastLng = loc.getLongitude();
                    }
                }
                public void onStatusChanged(String p, int st, Bundle ex) {}
                public void onProviderEnabled(String p) {}
                public void onProviderDisabled(String p) {}
            };
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, ll);
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0, ll);
            }
        } catch (Exception e) {}
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
