package com.poppath.tabmini.dashboard;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * E-ink friendly daily dashboard: calendar (one Google account), weather, to-do file.
 * Black on white, no animations, refreshes every 15 minutes.
 */
public class MainActivity extends Activity {

    // Which synced Google account's calendars to show.
    private static final String ACCOUNT = "waradhapobb@gmail.com";
    // Bangkok
    private static final double LAT = 13.75;
    private static final double LON = 100.52;
    private static final int DAYS_AHEAD = 7;
    private static final long REFRESH_MS = 15 * 60 * 1000L;
    private static final int REQ_CAL = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private String weatherText = "กำลังโหลดอากาศ...";
    private int weatherCode = -1;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            render();
            fetchWeather();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.WHITE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);
        sv.addView(root);
        setContentView(sv);
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CAL);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refresh);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        render();
    }

    // ---------- UI ----------

    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.BLACK);
        t.setTextSize(sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, 6, 0, 6);
        return t;
    }

    private void rule() {
        View v = new View(this);
        v.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 3);
        lp.setMargins(0, 18, 0, 18);
        root.addView(v, lp);
    }

    private LinearLayout newCard(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Doodles.card());
        card.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 28);
        root.addView(card, lp);
        card.addView(text(title, 22, true));
        return card;
    }

    private void render() {
        root.removeAllViews();
        Locale th = new Locale("th", "TH");
        Date now = new Date();

        // Header: cat mascot + date
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new Doodles.Mascot(this), new LinearLayout.LayoutParams(190, 190));
        LinearLayout hd = new LinearLayout(this);
        hd.setOrientation(LinearLayout.VERTICAL);
        hd.setPadding(24, 0, 0, 0);
        hd.addView(text("สวัสดี! วันนี้", 18, false));
        hd.addView(text(new SimpleDateFormat("EEEE d MMMM yyyy", th).format(now), 28, true));
        hd.addView(text("อัปเดต " + new SimpleDateFormat("HH:mm", th).format(now), 16, false));
        head.addView(hd);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.setMargins(0, 0, 0, 24);
        root.addView(head, hp);

        // Weather card with icon
        LinearLayout w = newCard("อากาศ");
        LinearLayout wr = new LinearLayout(this);
        wr.setOrientation(LinearLayout.HORIZONTAL);
        wr.setGravity(Gravity.CENTER_VERTICAL);
        int type = weatherCode < 0 ? Doodles.CLOUD : Doodles.WeatherIcon.typeFor(weatherCode);
        wr.addView(new Doodles.WeatherIcon(this, type), new LinearLayout.LayoutParams(170, 170));
        TextView wt = text(weatherText, 22, false);
        wt.setPadding(24, 0, 0, 0);
        wr.addView(wt);
        w.addView(wr);

        // Events card
        LinearLayout ev = newCard("นัดหมาย " + DAYS_AHEAD + " วันข้างหน้า");
        for (String line : loadEvents()) {
            ev.addView(text(line, 20, line.startsWith("▌")));
        }

        // To-do card
        LinearLayout td = newCard("สิ่งที่ต้องทำ");
        for (String line : loadTodos()) {
            td.addView(text(line, 20, false));
        }
    }

    // ---------- Calendar ----------

    private List<String> loadEvents() {
        List<String> out = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            out.add("ยังไม่ได้อนุญาตให้อ่านปฏิทิน");
            return out;
        }
        try {
            List<Long> ids = new ArrayList<>();
            try (Cursor c = getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,
                    new String[]{CalendarContract.Calendars._ID},
                    CalendarContract.Calendars.ACCOUNT_NAME + "=? AND " + CalendarContract.Calendars.VISIBLE + "=1",
                    new String[]{ACCOUNT}, null)) {
                while (c != null && c.moveToNext()) ids.add(c.getLong(0));
            }
            if (ids.isEmpty()) {
                out.add("ไม่พบปฏิทินของ " + ACCOUNT);
                return out;
            }
            StringBuilder sel = new StringBuilder(CalendarContract.Instances.CALENDAR_ID + " IN (");
            for (int i = 0; i < ids.size(); i++) sel.append(i == 0 ? "" : ",").append(ids.get(i));
            sel.append(")");

            Calendar start = Calendar.getInstance();
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);
            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_YEAR, DAYS_AHEAD);

            Uri.Builder ub = CalendarContract.Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(ub, start.getTimeInMillis());
            ContentUris.appendId(ub, end.getTimeInMillis());

            SimpleDateFormat dayFmt = new SimpleDateFormat("EEE d MMM", new Locale("th", "TH"));
            SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.US);
            String lastDay = "";
            java.util.Set<String> seen = new java.util.HashSet<>();
            try (Cursor c = getContentResolver().query(ub.build(),
                    new String[]{CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
                            CalendarContract.Instances.ALL_DAY},
                    sel.toString(), null, CalendarContract.Instances.BEGIN + " ASC")) {
                while (c != null && c.moveToNext()) {
                    String title = c.getString(0);
                    long begin = c.getLong(1);
                    boolean allDay = c.getInt(2) == 1;
                    SimpleDateFormat df = dayFmt;
                    if (allDay) {
                        df = new SimpleDateFormat("EEE d MMM", new Locale("th", "TH"));
                        df.setTimeZone(TimeZone.getTimeZone("UTC"));
                    }
                    // Skip multi-day events that began before today (they would show past dates).
                    if (!allDay && begin < start.getTimeInMillis()) continue;
                    if (allDay && begin + TimeZone.getDefault().getOffset(begin) < start.getTimeInMillis()) continue;
                    String day = df.format(new Date(begin));
                    String when = allDay ? "ทั้งวัน" : timeFmt.format(new Date(begin));
                    String name = title == null || title.isEmpty() ? "(ไม่มีชื่อ)" : title;
                    String key = day + when + name;
                    if (!seen.add(key)) continue; // same event in several calendars
                    if (!day.equals(lastDay)) {
                        out.add("▌" + day);
                        lastDay = day;
                    }
                    out.add("   " + when + "  " + name);
                }
            }
            if (out.isEmpty()) out.add("ไม่มีนัดหมาย");
        } catch (Exception e) {
            out.add("อ่านปฏิทินไม่ได้: " + e.getMessage());
        }
        return out;
    }

    // ---------- To-do ----------

    /** File: /sdcard/Android/data/<pkg>/files/todo.txt, one task per line. Push it with adb. */
    private List<String> loadTodos() {
        List<String> out = new ArrayList<>();
        File dir = getExternalFilesDir(null);
        File f = dir == null ? null : new File(dir, "todo.txt");
        if (f == null || !f.exists()) {
            out.add("ยังไม่มีไฟล์ todo.txt");
            return out;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) out.add("☐ " + line);
            }
        } catch (Exception e) {
            out.add("อ่าน todo ไม่ได้: " + e.getMessage());
        }
        if (out.isEmpty()) out.add("ไม่มีงานค้าง");
        return out;
    }

    // ---------- Weather (Open-Meteo, no API key) ----------

    private void fetchWeather() {
        new Thread(() -> {
            String result;
            int code = -1;
            try {
                URL url = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + LAT + "&longitude=" + LON
                        + "&current=temperature_2m,weather_code"
                        + "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                        + "&timezone=Asia%2FBangkok&forecast_days=1");
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setConnectTimeout(8000);
                con.setReadTimeout(8000);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
                    String l;
                    while ((l = br.readLine()) != null) sb.append(l);
                }
                JSONObject j = new JSONObject(sb.toString());
                JSONObject cur = j.getJSONObject("current");
                JSONObject d = j.getJSONObject("daily");
                code = cur.getInt("weather_code");
                result = "กรุงเทพฯ " + Math.round(cur.getDouble("temperature_2m")) + "°C  "
                        + describe(cur.getInt("weather_code")) + "\n"
                        + "สูงสุด " + Math.round(d.getJSONArray("temperature_2m_max").getDouble(0))
                        + "° ต่ำสุด " + Math.round(d.getJSONArray("temperature_2m_min").getDouble(0))
                        + "°  ฝน " + d.getJSONArray("precipitation_probability_max").getInt(0) + "%";
            } catch (Exception e) {
                result = "ดึงข้อมูลอากาศไม่ได้ (ตรวจสอบ Wi-Fi)";
            }
            final String r = result;
            final int fc = code;
            runOnUiThread(() -> {
                weatherText = r;
                weatherCode = fc;
                render();
            });
        }).start();
    }

    private static String describe(int code) {
        if (code == 0) return "ท้องฟ้าแจ่มใส";
        if (code <= 3) return "มีเมฆบางส่วน";
        if (code <= 48) return "หมอก";
        if (code <= 57) return "ฝนปรอย";
        if (code <= 67) return "ฝนตก";
        if (code <= 77) return "หิมะ";
        if (code <= 82) return "ฝนตกหนักเป็นช่วง";
        if (code <= 99) return "พายุฝนฟ้าคะนอง";
        return "";
    }
}
