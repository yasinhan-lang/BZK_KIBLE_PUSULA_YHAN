package com.yhan.kible;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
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
    Button bMode;
    final float[] rot = new float[9], ori = new float[3], rv = new float[5];
    float[] grav, geo;
    float heading = 0f, smooth = 0f, declination = 0f;
    boolean hasHeading = false, wasAligned = false;
    double lat = 37.8716, lon = 32.4846;
    boolean hasFix = false;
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
        head.setPadding(0, (int) (12 * d), 0, (int) (10 * d));
        TextView t1 = new TextView(this);
        t1.setText("KIBLE PUSULASI");
        t1.setTextColor(Color.WHITE);
        t1.setTextSize(24);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setGravity(Gravity.CENTER);
        TextView t2 = new TextView(this);
        t2.setText("Bozoklu Han");
        t2.setTextColor(Color.parseColor("#9FE1CB"));
        t2.setTextSize(14);
        t2.setTypeface(Typeface.create(Typeface.SERIF, Typeface.ITALIC));
        t2.setGravity(Gravity.CENTER);
        head.addView(t1);
        head.addView(t2);
        root.addView(head);

        tInfo = new TextView(this);
        tInfo.setTextSize(15);
        tInfo.setTextColor(Color.parseColor("#2C2C2A"));
        tInfo.setGravity(Gravity.CENTER);
        tInfo.setPadding(0, (int) (10 * d), 0, 0);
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
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable fr = new GradientDrawable();
        fr.setColor(Color.parseColor("#F3FBF8"));
        fr.setStroke((int) (1.2f * d), Color.parseColor("#0F6E56"));
        fr.setCornerRadius(10 * d);
        box.setBackground(fr);
        box.setPadding((int) (8 * d), 0, (int) (8 * d), (int) (5 * d));

        tHead = new TextView(this);
        tHead.setTextSize(10.5f);
        tHead.setTypeface(Typeface.DEFAULT_BOLD);
        tHead.setTextColor(Color.WHITE);
        tHead.setGravity(Gravity.CENTER);
        tHead.setLetterSpacing(0.06f);
        tHead.setPadding((int) (14 * d), (int) (2 * d), (int) (14 * d), (int) (3 * d));
        GradientDrawable hb = new GradientDrawable();
        hb.setColor(Color.parseColor("#0F6E56"));
        hb.setCornerRadii(new float[]{0, 0, 0, 0, 8 * d, 8 * d, 8 * d, 8 * d});
        tHead.setBackground(hb);
        box.addView(tHead, new LinearLayout.LayoutParams(-2, -2));

        tE = cell(); tB = cell(); tY = cell(); tX = cell();
        box.addView(pair(tE, tB, d));
        View sep = new View(this);
        sep.setBackgroundColor(Color.parseColor("#9FE1CB"));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, Math.max(1, (int) (0.8f * d)));
        sl.setMargins((int) (24 * d), (int) (1 * d), (int) (24 * d), (int) (1 * d));
        box.addView(sep, sl);
        box.addView(pair(tY, tX, d));

        tFoot = new TextView(this);
        tFoot.setTextSize(10f);
        tFoot.setTextColor(Color.parseColor("#5F5E5A"));
        tFoot.setGravity(Gravity.CENTER);
        box.addView(tFoot);

        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.setMargins((int) (14 * d), (int) (2 * d), (int) (14 * d), (int) (4 * d));
        root.addView(box, cl);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (4 * d));
        Button bLoc = new Button(this);
        bLoc.setText("Konum getir");
        bLoc.setAllCaps(false);
        bLoc.setOnClickListener(v -> requestLocation(true));
        bMode = new Button(this);
        bMode.setText("Kuzey sabit");
        bMode.setAllCaps(false);
        bMode.setOnClickListener(v -> {
            compass.northUp = !compass.northUp;
            bMode.setText(compass.northUp ? "Pusula modu" : "Kuzey sabit");
            compass.invalidate();
        });
        row.addView(bLoc, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(bMode, new LinearLayout.LayoutParams(0, -2, 1f));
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
        try { lm.removeUpdates(this); } catch (Exception ignored) { }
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
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 5, this);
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

    @Override
    public void onLocationChanged(Location l) {
        lat = l.getLatitude();
        lon = l.getLongitude();
        hasFix = true;
        if (last == null || !last.hasAccuracy() || !l.hasAccuracy() || l.getAccuracy() <= last.getAccuracy() + 5
                || l.getTime() - last.getTime() > 15000) last = l;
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
        tInfo.setText(String.format(new Locale("tr"), "%s%.5f, %.5f\nSapma %+.1f° (manyetik → gerçek kuzey)",
                hasFix ? "Konum: " : "Varsayılan: ", lat, lon, declination));
        compass.invalidate();
        updateCoord();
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

    TextView cell() {
        TextView t = new TextView(this);
        t.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        t.setTextSize(12f);
        t.setTextColor(Color.parseColor("#04342C"));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setTextIsSelectable(true);
        return t;
    }

    LinearLayout pair(TextView l, TextView r, float d) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, (int) (3 * d), 0, (int) (2 * d));
        row.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#9FE1CB"));
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(Math.max(1, (int) (0.8f * d)), -1);
        vl.setMargins(0, (int) (2 * d), 0, (int) (2 * d));
        row.addView(v, vl);
        row.addView(r, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    static CharSequence lv(String label, String value) {
        return Html.fromHtml("<font color='#0F6E56'><b>" + label + "</b></font>&nbsp;" + value);
    }

    void updateCoord() {
        Locale tr = new Locale("tr");
        int dom = (int) (Math.round(lon / 3.0) * 3);
        double[] yx = tm3(lat, lon, dom);
        String acc = (last != null && last.hasAccuracy()) ? String.format(tr, "±%.1f m", last.getAccuracy()) : "konum bekleniyor";
        String alt = (last != null && last.hasAltitude()) ? String.format(tr, "%.2f m", last.getAltitude()) : "-";
        String src = (last != null && LocationManager.GPS_PROVIDER.equals(last.getProvider())) ? "GPS" : (last != null ? "AĞ" : "VARSAYILAN");
        tHead.setText("ITRF96 · " + src + " " + acc);
        tE.setText(lv("E", String.format(tr, "%.8f°", lat)));
        tB.setText(lv("B", String.format(tr, "%.8f°", lon)));
        tY.setText(lv("Y", String.format(tr, "%,.3f", yx[0])));
        tX.setText(lv("X", String.format(tr, "%,.3f", yx[1])));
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
