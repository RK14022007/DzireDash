package app.dzire.dash;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.location.*;
import android.media.AudioManager;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.net.URL;
import java.util.*;

public class MainActivity extends Activity implements LocationListener {
    private TextView speed, weather;
    private TextToSpeech tts;
    private boolean ttsReady;
    private long lastWeather;
    private final BroadcastReceiver accOn = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { greet(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = box(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(8, 12, 20));
        root.setPadding(24, 16, 24, 16);

        LinearLayout top = box(LinearLayout.HORIZONTAL);
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm a  EEE d MMM");
        clock.setFormat24Hour("HH:mm  EEE d MMM");
        clock.setTextSize(28); clock.setTextColor(Color.WHITE);
        weather = text("--°C", 28);
        weather.setGravity(Gravity.END);
        top.addView(clock, weight(1));
        top.addView(weather, weight(1));
        root.addView(top);

        LinearLayout mid = box(LinearLayout.HORIZONTAL);
        mid.addView(new CarView(this), new LinearLayout.LayoutParams(0, -1, 3));
        speed = text("0\nkm/h", 48);
        speed.setGravity(Gravity.CENTER);
        mid.addView(speed, new LinearLayout.LayoutParams(0, -1, 2));
        root.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = box(LinearLayout.HORIZONTAL);
        button(bar, "⏮", v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        button(bar, "⏯", v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        button(bar, "⏭", v -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        button(bar, "Apps", v -> showApps());
        root.addView(bar);
        setContentView(root);

        tts = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            greet();
        });
        IntentFilter f = new IntentFilter();
        for (String a : new String[]{"com.xy.acc.on", "xy.android.acc.on",
                "com.xyauto.acc.on", "com.android.action.ACC_ON"}) f.addAction(a);
        registerReceiver(accOn, f);

        if (Build.VERSION.SDK_INT >= 23 && !hasLocation())
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    private void greet() {
        if (ttsReady) tts.speak("Welcome to your Dzire. Drive safely.",
                TextToSpeech.QUEUE_FLUSH, null);
    }

    private boolean hasLocation() {
        return Build.VERSION.SDK_INT < 23 || checkSelfPermission(
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onResume() {
        super.onResume();
        if (!hasLocation()) return;
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        for (String pr : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER})
            if (lm.getAllProviders().contains(pr)) lm.requestLocationUpdates(pr, 1000, 0, this);
    }

    @Override protected void onPause() {
        super.onPause();
        ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(this);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(accOn);
        tts.shutdown();
        super.onDestroy();
    }

    @Override public void onBackPressed() { /* stay on home screen */ }

    @Override public void onLocationChanged(Location l) {
        if (l.hasSpeed()) speed.setText(Math.round(l.getSpeed() * 3.6f) + "\nkm/h");
        long now = SystemClock.elapsedRealtime();
        if (lastWeather == 0 || now - lastWeather > 15 * 60000) {
            lastWeather = now;
            fetchWeather(l.getLatitude(), l.getLongitude());
        }
    }
    @Override public void onStatusChanged(String p, int s, Bundle e) {}
    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}

    private void fetchWeather(double lat, double lon) {
        new Thread(() -> {
            try (Scanner in = new Scanner(new URL(String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m",
                    lat, lon)).openStream()).useDelimiter("\\A")) {
                long t = Math.round(new JSONObject(in.next())
                        .getJSONObject("current").getDouble("temperature_2m"));
                runOnUiThread(() -> weather.setText(t + "°C"));
            } catch (Exception e) {
                lastWeather = 0; // retry on next fix
            }
        }).start();
    }

    private void media(int key) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void showApps() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(pm).toString();
        new AlertDialog.Builder(this).setTitle("Apps").setItems(names, (d, i) -> {
            ActivityInfo a = apps.get(i).activityInfo;
            startActivity(new Intent(Intent.ACTION_MAIN)
                    .setClassName(a.packageName, a.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }).show();
    }

    private LinearLayout box(int o) {
        LinearLayout l = new LinearLayout(this); l.setOrientation(o); return l;
    }
    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
        return t;
    }
    private LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, -2, w);
    }
    private void button(LinearLayout bar, String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label); b.setTextSize(24); b.setOnClickListener(l);
        bar.addView(b, weight(1));
    }
}
