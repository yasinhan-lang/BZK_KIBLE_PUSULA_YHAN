package com.yhan.kible;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.text.Html;
import android.view.Gravity;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener, LocationListener {

    static final double KABE_LAT = 21.4225, KABE_LON = 39.8262;

    SensorManager sm;
    LocationManager lm;
    CompassView compass;
    TextView tInfo, tStatus, tHead, tE, tB, tY, tX, tFoot;
    Location last;
    Button bMode, bRec;
    boolean recOn = false, recTrack = false;
    int recSec = 1;
    long recLastT = 0;
    long recStart = 0;
    final java.util.ArrayList<double[]> recPts = new java.util.ArrayList<>();
    final float[] rot = new float[9], ori = new float[3], rv = new float[5];
    float[] grav, geo;
    float heading = 0f, smooth = 0f, declination = 0f;
    boolean hasHeading = false, wasAligned = false;
    double lat = 37.8716, lon = 32.4846;
    boolean hasFix = false;
    double sW = 0, sLat = 0, sLon = 0, sAlt = 0;
    int nAvg = 0;
    boolean gpsAvg = false, avgOn = false;
    GradientDrawable hbg;
    int accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.parseColor("#085041"));
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F6F5F1"));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER);
        head.setBackgroundColor(Color.parseColor("#0F6E56"));
        head.setPadding(0, (int) (12 * d), 0, (int) (9 * d));
        TextView t1 = new TextView(this);
        t1.setText("KIBLE PUSULASI");
        t1.setTextColor(Color.parseColor("#FAC775"));
        t1.setTextSize(27);
        t1.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        t1.setLetterSpacing(0.12f);
        t1.setShadowLayer(4 * d, 0, 2 * d, Color.parseColor("#04342C"));
        t1.setGravity(Gravity.CENTER);
        head.addView(t1);
        LinearLayout sub = new LinearLayout(this);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, (int) (3 * d), 0, 0);
        TextView t2 = new TextView(this);
        t2.setText("BozokluHAN");
        t2.setTextColor(Color.WHITE);
        t2.setTextSize(15);
        t2.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        t2.setLetterSpacing(0.05f);
        t2.setPadding((int) (10 * d), 0, (int) (10 * d), 0);
        sub.addView(goldLine(d));
        sub.addView(t2);
        sub.addView(goldLine(d));
        head.addView(sub);
        root.addView(head);

        tInfo = new TextView(this);
        tInfo.setTextSize(12.5f);
        tInfo.setTextColor(Color.parseColor("#2C2C2A"));
        tInfo.setGravity(Gravity.CENTER);
        tInfo.setPadding(0, (int) (6 * d), 0, 0);
        root.addView(tInfo);

        compass = new CompassView(this);
        root.addView(compass, new LinearLayout.LayoutParams(-1, 0, 1f));

        tStatus = new TextView(this);
        tStatus.setTextSize(15);
        tStatus.setGravity(Gravity.CENTER);
        tStatus.setTypeface(Typeface.DEFAULT_BOLD);
        tStatus.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (6 * d));
        root.addView(tStatus);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable fr = new GradientDrawable();
        fr.setColor(Color.parseColor("#F3FBF8"));
        fr.setStroke((int) (1.3f * d), Color.parseColor("#0F6E56"));
        fr.setCornerRadius(10 * d);
        box.setBackground(fr);
        box.setPadding((int) (1.3f * d), (int) (1.3f * d), (int) (1.3f * d), (int) (1.3f * d));

        tHead = new TextView(this);
        tHead.setTextSize(10.5f);
        tHead.setTypeface(Typeface.DEFAULT_BOLD);
        tHead.setTextColor(Color.WHITE);
        tHead.setGravity(Gravity.CENTER);
        tHead.setLetterSpacing(0.05f);
        tHead.setPadding(0, (int) (3 * d), 0, (int) (3 * d));
        GradientDrawable hb = new GradientDrawable();
        hbg = hb;
        hb.setColor(Color.parseColor("#0F6E56"));
        float hr = 9 * d;
        hb.setCornerRadii(new float[]{hr, hr, hr, hr, 0, 0, 0, 0});
        tHead.setBackground(hb);
        box.addView(tHead, new LinearLayout.LayoutParams(-1, -2));

        tE = cell(); tB = cell(); tY = cell(); tX = cell();
        box.addView(pair(tE, tB, d));
        box.addView(hLine(d));
        box.addView(pair(tY, tX, d));
        box.addView(hLine(d));

        tFoot = new TextView(this);
        tFoot.setTextSize(10f);
        tFoot.setTextColor(Color.parseColor("#444441"));
        tFoot.setGravity(Gravity.CENTER);
        tFoot.setPadding(0, (int) (3 * d), 0, (int) (3 * d));
        box.addView(tFoot);

        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.setMargins((int) (14 * d), (int) (2 * d), (int) (14 * d), (int) (6 * d));
        box.setClickable(true);
        box.setOnClickListener(v -> {
            avgOn = !avgOn;
            resetAvg();
            hbg.setColor(Color.parseColor(avgOn ? "#BA7517" : "#0F6E56"));
            android.widget.Toast.makeText(this, avgOn ? "Ölçüm ortalaması başladı" : "Ölçüm ortalaması kapatıldı", android.widget.Toast.LENGTH_SHORT).show();
            if (last != null && !avgOn) { lat = last.getLatitude(); lon = last.getLongitude(); }
            updateCalc();
        });
        root.addView(box, cl);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding((int) (10 * d), 0, (int) (10 * d), (int) (6 * d));
        Button bLoc = framed("Konum\ngetir", d);
        bLoc.setOnClickListener(v -> { resetAvg(); requestLocation(true); updateCalc(); });
        Button bShare = framed("Konum\npaylaş", d);
        bShare.setOnClickListener(v -> share());
        bMode = framed("Kuzey\nsabit", d);
        bMode.setOnClickListener(v -> {
            compass.northUp = !compass.northUp;
            bMode.setText(compass.northUp ? "Pusula\nmodu" : "Kuzey\nsabit");
            compass.invalidate();
        });
        bRec = framed("Kaydet\n●", d);
        bRec.setOnClickListener(v -> toggleRec());
        for (Button bt : new Button[]{bLoc, bShare, bMode, bRec}) {
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, (int) (36 * d), 1f);
            bl.setMargins((int) (2.5f * d), 0, (int) (2.5f * d), 0);
            row.addView(bt, bl);
        }
        root.addView(row);

        TextView foot = new TextView(this);
        foot.setText("© 2026 Yasin HAN · Tüm hakları saklıdır.");
        foot.setTextSize(11);
        foot.setTextColor(Color.parseColor("#888780"));
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, 0, 0, (int) (8 * d));
        root.addView(foot);

        setContentView(root);
        updateCalc();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Sensor r = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (r != null) {
            sm.registerListener(this, r, SensorManager.SENSOR_DELAY_GAME);
        } else {
            Sensor a = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            Sensor m = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            if (a != null) sm.registerListener(this, a, SensorManager.SENSOR_DELAY_GAME);
            if (m != null) sm.registerListener(this, m, SensorManager.SENSOR_DELAY_GAME);
        }
        Sensor mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (mag != null && r != null) sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI);
        requestLocation(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);
        if (!recOn) try { lm.removeUpdates(this); } catch (Exception ignored) { }
    }

    void requestLocation(boolean userAsked) {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 7);
            return;
        }
        try {
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            if (best != null) onLocationChanged(best);
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000, 20, this);
            if (userAsked && !hasFix) tInfo.setText("Konum aranıyor… GPS'in açık olduğundan emin ol");
        } catch (SecurityException ignored) { }
    }

    @Override
    public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) requestLocation(true);
        else tInfo.setText("Konum izni verilmedi · Konya merkez kullanılıyor");
    }

    void resetAvg() { sW = 0; sLat = 0; sLon = 0; sAlt = 0; nAvg = 0; gpsAvg = false; }

    long lastGpsTime = 0;

    @Override
    public void onLocationChanged(Location l) {
        boolean gps = LocationManager.GPS_PROVIDER.equals(l.getProvider());
        boolean fresh = Math.abs(System.currentTimeMillis() - l.getTime()) < 10000;
        if (gps && fresh) lastGpsTime = System.currentTimeMillis();
        if (!gps && System.currentTimeMillis() - lastGpsTime < 15000) return;
        float acc = l.hasAccuracy() ? Math.max(l.getAccuracy(), 0.5f) : 30f;
        if (avgOn && gps && fresh && acc <= 40f) {
            if (nAvg > 0) {
                float[] dist = new float[1];
                Location.distanceBetween(sLat / sW, sLon / sW, l.getLatitude(), l.getLongitude(), dist);
                if (dist[0] > Math.max(8f, 2.5f * acc)) resetAvg();
            }
            double w = 1.0 / (acc * acc);
            sW += w; sLat += w * l.getLatitude(); sLon += w * l.getLongitude(); sAlt += w * l.getAltitude();
            nAvg++;
            lat = sLat / sW; lon = sLon / sW;
        } else if (!avgOn || nAvg == 0) {
            lat = l.getLatitude();
            lon = l.getLongitude();
        }
        hasFix = true;
        last = l;
        if (recOn && gps && fresh && l.getTime() - recLastT >= recSec * 1000L - 300) {
            recPts.add(new double[]{l.getLatitude(), l.getLongitude(), l.getAltitude(), acc, l.getTime()});
            recLastT = l.getTime();
        }
        if (recOn) bRec.setText((recTrack ? "İz " : "") + "Durdur\n■ " + recPts.size());
        GeomagneticField gf = new GeomagneticField((float) lat, (float) lon, (float) l.getAltitude(), System.currentTimeMillis());
        declination = gf.getDeclination();
        updateCalc();
    }

    @Override public void onStatusChanged(String p, int s, Bundle e) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }

    void updateCalc() {
        double a = Math.toRadians(lat), c = Math.toRadians(KABE_LAT), dl = Math.toRadians(KABE_LON - lon);
        double y = Math.sin(dl) * Math.cos(c);
        double x = Math.cos(a) * Math.sin(c) - Math.sin(a) * Math.cos(c) * Math.cos(dl);
        double br = (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
        double h = Math.pow(Math.sin((c - a) / 2), 2) + Math.cos(a) * Math.cos(c) * Math.pow(Math.sin(dl / 2), 2);
        double km = 2 * 6371.0088 * Math.asin(Math.sqrt(h));
        compass.qibla = (float) br;
        compass.km = km;
        updateInfo();
        compass.invalidate();
        updateCoord();
    }

    static final String[] DIRS = {"K", "KKD", "KD", "DKD", "D", "DGD", "GD", "GGD", "G", "GGB", "GB", "BGB", "B", "BKB", "KB", "KKB"};

    void updateInfo() {
        String yon = DIRS[Math.round(compass.qibla / 22.5f) % 16];
        tInfo.setText(String.format(new Locale("tr"), "Kıble %.1f° (%s)  ·  Telefon %.0f°\n%sSapma %+.1f° (manyetik → gerçek kuzey)",
                compass.qibla, yon, compass.heading, hasFix ? "" : "Varsayılan konum · ", declination));
    }

    static String dms(double v) {
        double a = Math.abs(v);
        int dd = (int) a;
        int mm = (int) ((a - dd) * 60);
        double ss = ((a - dd) * 60 - mm) * 60;
        if (ss >= 59.99995) { ss = 0; mm++; }
        if (mm >= 60) { mm = 0; dd++; }
        return String.format(new Locale("tr"), "%d°%02d'%07.4f\"", dd, mm, ss);
    }

    static double[] tm3(double latD, double lonD, double lon0D) {
        double a = 6378137.0, f = 1 / 298.257222101, e2 = f * (2 - f), e4 = e2 * e2, e6 = e4 * e2, ep2 = e2 / (1 - e2);
        double phi = Math.toRadians(latD), lam = Math.toRadians(lonD - lon0D);
        double sn = Math.sin(phi), cs = Math.cos(phi), tn = Math.tan(phi);
        double N = a / Math.sqrt(1 - e2 * sn * sn), T = tn * tn, C = ep2 * cs * cs, A = lam * cs;
        double M = a * ((1 - e2 / 4 - 3 * e4 / 64 - 5 * e6 / 256) * phi
                - (3 * e2 / 8 + 3 * e4 / 32 + 45 * e6 / 1024) * Math.sin(2 * phi)
                + (15 * e4 / 256 + 45 * e6 / 1024) * Math.sin(4 * phi)
                - (35 * e6 / 3072) * Math.sin(6 * phi));
        double x = N * (A + (1 - T + C) * A * A * A / 6 + (5 - 18 * T + T * T + 72 * C - 58 * ep2) * Math.pow(A, 5) / 120);
        double y = M + N * tn * (A * A / 2 + (5 - T + 9 * C + 4 * C * C) * Math.pow(A, 4) / 24
                + (61 - 58 * T + T * T + 600 * C - 330 * ep2) * Math.pow(A, 6) / 720);
        return new double[]{500000 + x, y};
    }

    View goldLine(float d) {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#FAC775"));
        v.setLayoutParams(new LinearLayout.LayoutParams((int) (34 * d), Math.max(1, (int) (1.2f * d))));
        return v;
    }

    View hLine(float d) {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#5DCAA5"));
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, (int) (0.9f * d))));
        return v;
    }

    Button framed(String txt, float d) {
        Button b = new Button(this);
        b.setText(txt);
        b.setAllCaps(false);
        b.setTextSize(10.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.parseColor("#0F6E56"));
        b.setSingleLine(false);
        b.setMaxLines(2);
        b.setLineSpacing(0, 0.9f);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setPadding((int) (3 * d), (int) (1 * d), (int) (3 * d), (int) (1 * d));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        if (Build.VERSION.SDK_INT >= 26)
            b.setAutoSizeTextTypeUniformWithConfiguration(7, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        b.setStateListAnimator(null);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setStroke((int) (1.3f * d), Color.parseColor("#0F6E56"));
        g.setCornerRadius(7 * d);
        b.setBackground(g);
        return b;
    }

    void toggleRec() {
        GradientDrawable g = (GradientDrawable) bRec.getBackground();
        if (!recOn) {
            askRec();
            return;
        }
        stopRec();
    }

    void askRec() {
        float d = getResources().getDisplayMetrics().density;
        android.content.SharedPreferences sp = getSharedPreferences("kayit", MODE_PRIVATE);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding((int) (22 * d), (int) (8 * d), (int) (22 * d), 0);
        android.widget.RadioGroup rg = new android.widget.RadioGroup(this);
        android.widget.RadioButton r1 = new android.widget.RadioButton(this);
        r1.setText("Nokta kaydı (ölçümler + ortalama)");
        r1.setId(1);
        android.widget.RadioButton r2 = new android.widget.RadioButton(this);
        r2.setText("İz kaydı (yürüyüş / araç izi, KML)");
        r2.setId(2);
        rg.addView(r1);
        rg.addView(r2);
        rg.check(sp.getBoolean("iz", false) ? 2 : 1);
        lay.addView(rg);
        TextView lb = new TextView(this);
        lb.setText("Kaç saniyede bir kayıt yapılsın?");
        lb.setPadding(0, (int) (12 * d), 0, (int) (4 * d));
        lay.addView(lb);
        LinearLayout qr = new LinearLayout(this);
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(sp.getInt("sn", 1)));
        et.setSelectAllOnFocus(true);
        et.setGravity(Gravity.CENTER);
        qr.addView(et, new LinearLayout.LayoutParams((int) (70 * d), -2));
        for (int v : new int[]{1, 5, 10, 30, 60}) {
            Button q = new Button(this);
            q.setText(String.valueOf(v));
            q.setMinWidth(0);
            q.setMinimumWidth(0);
            q.setOnClickListener(x -> et.setText(String.valueOf(v)));
            qr.addView(q, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        lay.addView(qr);
        TextView nt = new TextView(this);
        nt.setText("Saniye (1–3600). Kayıt sırasında uygulamayı açık tut.");
        nt.setTextSize(12);
        nt.setTextColor(Color.parseColor("#5F5E5A"));
        lay.addView(nt);
        final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle("Koordinat kaydı")
                .setView(lay)
                .setPositiveButton("Başlat", null)
                .setNegativeButton("Vazgeç", null)
                .create();
        dlg.setOnShowListener(x -> dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(y -> {
            int sn;
            try { sn = Integer.parseInt(et.getText().toString().trim()); } catch (Exception ex) { sn = -1; }
            if (sn < 1 || sn > 3600) { et.setError("1 ile 3600 arası saniye gir"); return; }
            recSec = sn;
            recTrack = rg.getCheckedRadioButtonId() == 2;
            sp.edit().putInt("sn", sn).putBoolean("iz", recTrack).apply();
            dlg.dismiss();
            startRec();
        }));
        dlg.show();
    }

    void startRec() {
        GradientDrawable g = (GradientDrawable) bRec.getBackground();
        {
            recPts.clear();
            recLastT = 0;
            recOn = true;
            recStart = System.currentTimeMillis();
            g.setColor(Color.parseColor("#FCEBEB"));
            g.setStroke((int) (1.3f * getResources().getDisplayMetrics().density), Color.parseColor("#A32D2D"));
            bRec.setTextColor(Color.parseColor("#A32D2D"));
            bRec.setText((recTrack ? "İz " : "") + "Durdur\n■ 0");
            android.widget.Toast.makeText(this, (recTrack ? "İz kaydı" : "Nokta kaydı") + " başladı · " + recSec + " sn aralık", android.widget.Toast.LENGTH_SHORT).show();
            requestLocation(false);
        }
    }

    void stopRec() {
        GradientDrawable g = (GradientDrawable) bRec.getBackground();
        recOn = false;
        g.setColor(Color.WHITE);
        g.setStroke((int) (1.3f * getResources().getDisplayMetrics().density), Color.parseColor("#0F6E56"));
        bRec.setTextColor(Color.parseColor("#0F6E56"));
        bRec.setText("Kaydet\n●");
        if (recPts.isEmpty()) {
            android.widget.Toast.makeText(this, "Kayıt durdu · GPS ölçümü alınamadı", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        saveRec();
    }

    void saveRec() {
        Locale tr = new Locale("tr");
        java.text.SimpleDateFormat tf = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", tr);
        String base = (recTrack ? "BzkIz_" : "BzkNokta_") + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new java.util.Date(recStart));
        String name = base + ".txt";
        double len = 0;
        for (int k = 1; k < recPts.size(); k++) {
            float[] dd = new float[1];
            Location.distanceBetween(recPts.get(k - 1)[0], recPts.get(k - 1)[1], recPts.get(k)[0], recPts.get(k)[1], dd);
            len += dd[0];
        }
        double sw = 0, sla = 0, slo = 0, sal = 0;
        for (double[] q : recPts) { double w = 1 / (q[3] * q[3]); sw += w; sla += w * q[0]; slo += w * q[1]; sal += w * q[2]; }
        double mla = sla / sw, mlo = slo / sw, mal = sal / sw;
        int dom = (int) (Math.round(mlo / 3.0) * 3);
        StringBuilder sb = new StringBuilder();
        sb.append("Bzk.Kıble · Koordinat kaydı · ITRF96 · TM3 DOM ").append(dom).append("° · GRS80\r\n");
        sb.append("Tür: ").append(recTrack ? "İz kaydı" : "Nokta kaydı").append("   Aralık: ").append(recSec).append(" sn\r\n");
        sb.append("Başlangıç: ").append(tf.format(new java.util.Date(recStart))).append("   Ölçüm sayısı: ").append(recPts.size());
        if (recTrack) sb.append(String.format(tr, "   İz uzunluğu: %.2f m", len));
        sb.append("\r\n");
        sb.append("No\tY\tX\tElips.yük\tE\tB\tHassasiyet(m)\tZaman\r\n");
        int i = 1;
        for (double[] q : recPts) {
            double[] yx = tm3(q[0], q[1], dom);
            sb.append(String.format(tr, "%d\t%.3f\t%.3f\t%.2f\t%.8f\t%.8f\t%.1f\t%s\r\n", i++, yx[0], yx[1], q[2], q[0], q[1], q[3],
                    tf.format(new java.util.Date((long) q[4]))));
        }
        double[] myx = tm3(mla, mlo, dom);
        if (!recTrack) sb.append(String.format(tr, "ORT\t%.3f\t%.3f\t%.2f\t%.8f\t%.8f\t(ağırlıklı ortalama)\r\n", myx[0], myx[1], mal, mla, mlo));
        sb.append("© 2026 Yasin HAN · Tüm hakları saklıdır.\r\n");
        String where;
        android.net.Uri uri, kuri = null;
        try {
            Object[] r1 = writeOut(name, "text/plain", sb.toString());
            uri = (android.net.Uri) r1[0];
            where = (String) r1[1];
            if (recTrack) {
                StringBuilder k = new StringBuilder();
                k.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<kml xmlns=\"http://www.opengis.net/kml/2.2\"><Document><name>").append(base).append("</name>\n");
                k.append("<Style id=\"iz\"><LineStyle><color>ff00d7ff</color><width>3</width></LineStyle></Style>\n");
                k.append("<Placemark><name>").append(base).append("</name><styleUrl>#iz</styleUrl><LineString><tessellate>1</tessellate><coordinates>\n");
                for (double[] q : recPts) k.append(String.format(Locale.US, "%.8f,%.8f,%.2f\n", q[1], q[0], q[2]));
                k.append("</coordinates></LineString></Placemark>\n");
                double[] f0 = recPts.get(0), f1 = recPts.get(recPts.size() - 1);
                k.append(String.format(Locale.US, "<Placemark><name>Başlangıç</name><Point><coordinates>%.8f,%.8f</coordinates></Point></Placemark>\n", f0[1], f0[0]));
                k.append(String.format(Locale.US, "<Placemark><name>Bitiş</name><Point><coordinates>%.8f,%.8f</coordinates></Point></Placemark>\n", f1[1], f1[0]));
                k.append("</Document></kml>\n");
                Object[] r2 = writeOut(base + ".kml", "application/vnd.google-earth.kml+xml", k.toString());
                kuri = (android.net.Uri) r2[0];
                where += "\n" + r2[1];
            }
        } catch (Exception ex) {
            android.widget.Toast.makeText(this, "Dosya yazılamadı: " + ex.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        final android.net.Uri kfu = kuri;
        final android.net.Uri fu = uri;
        final String txt = sb.toString();
        new android.app.AlertDialog.Builder(this)
                .setTitle("Kayıt tamamlandı")
                .setMessage(recTrack
                        ? String.format(tr, "%d nokta kaydedildi (%d sn aralık).\nİz uzunluğu: %.2f m\n\nDosyalar:\n%s", recPts.size(), recSec, len, where)
                        : String.format(tr, "%d ölçüm kaydedildi (%d sn aralık).\n\nOrtalama:\nY:%.3f X:%.3f\nE:%.8f B:%.8f\n\nDosya: %s", recPts.size(), recSec, myx[0], myx[1], mla, mlo, where))
                .setPositiveButton("Paylaş", (dd, w) -> {
                    Intent it = new Intent(Intent.ACTION_SEND);
                    it.setType("text/plain");
                    if (fu != null && kfu != null) {
                        it = new Intent(Intent.ACTION_SEND_MULTIPLE);
                        it.setType("*/*");
                        java.util.ArrayList<android.net.Uri> ul = new java.util.ArrayList<>();
                        ul.add(fu); ul.add(kfu);
                        it.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ul);
                        it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } else if (fu != null) { it.putExtra(Intent.EXTRA_STREAM, fu); it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                    else it.putExtra(Intent.EXTRA_TEXT, txt);
                    startActivity(Intent.createChooser(it, "Kaydı paylaş"));
                })
                .setNegativeButton("Tamam", null)
                .show();
    }

    Object[] writeOut(String name, String mime, String content) throws Exception {
        byte[] data = content.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (Build.VERSION.SDK_INT >= 29) {
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name);
            cv.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime);
            cv.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/BzkKible");
            android.net.Uri u = getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            try (java.io.OutputStream os = getContentResolver().openOutputStream(u)) { os.write(data); }
            return new Object[]{u, "İndirilenler/BzkKible/" + name};
        }
        java.io.File dir = new java.io.File(getExternalFilesDir(null), "BzkKible");
        dir.mkdirs();
        java.io.File f = new java.io.File(dir, name);
        try (java.io.FileOutputStream os = new java.io.FileOutputStream(f)) { os.write(data); }
        return new Object[]{null, f.getAbsolutePath()};
    }

    void share() {
        Locale tr = new Locale("tr");
        int dom = (int) (Math.round(lon / 3.0) * 3);
        double[] yx = tm3(lat, lon, dom);
        String t = String.format(tr, "Konum (ITRF96)\nE:%.8f B:%.8f\nY:%.3f X:%.3f (TM3 DOM %d°)\n", lat, lon, yx[0], yx[1], dom)
                + String.format(Locale.US, "https://maps.google.com/?q=%.8f,%.8f", lat, lon);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, t);
        startActivity(Intent.createChooser(i, "Konum paylaş"));
    }

    TextView cell() {
        TextView t = new TextView(this);
        t.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        t.setTextSize(12f);
        t.setTextColor(Color.parseColor("#04342C"));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        return t;
    }

    LinearLayout pair(TextView l, TextView r, float d) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, (int) (4 * d), 0, (int) (4 * d));
        row.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#9FE1CB"));
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(Math.max(1, (int) (0.8f * d)), -1);
        vl.setMargins(0, (int) (-3 * d), 0, (int) (-2 * d));
        row.addView(v, vl);
        row.addView(r, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    static CharSequence lv(String label, String value) {
        return Html.fromHtml("<font color='#0F6E56'><b>" + label + "</b></font>" + value);
    }

    void updateCoord() {
        Locale tr = new Locale("tr");
        int dom = (int) (Math.round(lon / 3.0) * 3);
        double[] yx = tm3(lat, lon, dom);
        String acc = (last != null && last.hasAccuracy()) ? String.format(tr, "±%.1f m", last.getAccuracy()) : "konum bekleniyor";
        String alt = (nAvg > 0) ? String.format(tr, "%.2f m", sAlt / sW) : (last != null && last.hasAltitude()) ? String.format(tr, "%.2f m", last.getAltitude()) : "-";
        String src = (last != null && LocationManager.GPS_PROVIDER.equals(last.getProvider())) ? "GPS" : (last != null ? "AĞ" : "VARSAYILAN");
        tHead.setText(avgOn ? "ORTALAMA AÇIK · " + nAvg + " ölçüm · " + acc + " · kapatmak için dokun"
                : "ITRF96 · " + src + " " + acc + " · ortalama için dokun");
        tE.setText(lv("E:", String.format(tr, "%.8f", lat)));
        tB.setText(lv("B:", String.format(tr, "%.8f", lon)));
        tY.setText(lv("Y:", String.format(tr, "%.3f", yx[0])));
        tX.setText(lv("X:", String.format(tr, "%.3f", yx[1])));
        tFoot.setText(String.format(tr, "TM3 · DOM %d° · GRS80 · Elips. yük. %s", dom, alt));
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        int t = e.sensor.getType();
        if (t == Sensor.TYPE_MAGNETIC_FIELD) {
            geo = e.values.clone();
            if (sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null) return;
        }
        if (t == Sensor.TYPE_ACCELEROMETER) grav = e.values.clone();
        boolean ok = false;
        if (t == Sensor.TYPE_ROTATION_VECTOR) {
            int n = Math.min(e.values.length, 4);
            float[] v = new float[n];
            System.arraycopy(e.values, 0, v, 0, n);
            SensorManager.getRotationMatrixFromVector(rot, v);
            ok = true;
        } else if (grav != null && geo != null) {
            ok = SensorManager.getRotationMatrix(rot, null, grav, geo);
        }
        if (!ok) return;
        float[] out = new float[9];
        int dr = getWindowManager().getDefaultDisplay().getRotation();
        if (dr == Surface.ROTATION_90) SensorManager.remapCoordinateSystem(rot, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, out);
        else if (dr == Surface.ROTATION_270) SensorManager.remapCoordinateSystem(rot, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, out);
        else System.arraycopy(rot, 0, out, 0, 9);
        SensorManager.getOrientation(out, ori);
        float mag = (float) Math.toDegrees(ori[0]);
        heading = ((mag + declination) % 360 + 360) % 360;
        if (!hasHeading) { smooth = heading; hasHeading = true; }
        float diff = ((heading - smooth + 540) % 360) - 180;
        smooth = ((smooth + diff * 0.15f) % 360 + 360) % 360;
        compass.heading = smooth;
        compass.invalidate();
        updateInfo();
        updateStatus();
    }

    void updateStatus() {
        float off = ((compass.qibla - smooth + 540) % 360) - 180;
        boolean aligned = Math.abs(off) <= 3f;
        compass.aligned = aligned;
        if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            tStatus.setTextColor(Color.parseColor("#BA7517"));
            tStatus.setText("Pusulayı kalibre et: telefonu havada 8 çizerek çevir");
        } else if (aligned) {
            tStatus.setTextColor(Color.parseColor("#0F6E56"));
            tStatus.setText("✓ Kıble yönündesin");
        } else {
            tStatus.setTextColor(Color.parseColor("#2C2C2A"));
            tStatus.setText(String.format(new Locale("tr"), "%s %.0f° dön", off > 0 ? "Sağa →" : "← Sola", Math.abs(off)));
        }
        if (aligned && !wasAligned) {
            Vibrator vb = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vb != null) vb.vibrate(60);
        }
        wasAligned = aligned;
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) {
        if (s.getType() == Sensor.TYPE_MAGNETIC_FIELD) accuracy = a;
    }
}
