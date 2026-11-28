package com.yhan.kible;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import java.util.Locale;

public class CompassView extends View {

    float heading = 0f, qibla = 0f;
    double km = 0;
    boolean northUp = false, aligned = false;

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final float d;
    static final String[] DIRS = {"K", "KKD", "KD", "DKD", "D", "DGD", "GD", "GGD", "G", "GGB", "GB", "BGB", "B", "BKB", "KB", "KKB"};

    public CompassView(Context c) {
        super(c);
        d = getResources().getDisplayMetrics().density;
        tp.setTextAlign(Paint.Align.CENTER);
    }

    float px(float ang, float r) { return (float) (r * Math.sin(Math.toRadians(ang))); }
    float py(float ang, float r) { return (float) (-r * Math.cos(Math.toRadians(ang))); }

    void text(Canvas c, String s, float x, float y, float size, int color, boolean bold) {
        tp.setTextSize(size);
        tp.setColor(color);
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.drawText(s, x, y - (tp.ascent() + tp.descent()) / 2, tp);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float R = Math.min(w, h) / 2f - 34 * d;
        c.save();
        c.translate(w / 2f, h / 2f);
        float rot = northUp ? 0 : -heading;
        int ink = Color.parseColor("#2C2C2A"), muted = Color.parseColor("#888780");
        int red = Color.parseColor("#E24B4A"), teal = Color.parseColor("#1D9E75");
        int tealD = Color.parseColor("#0F6E56"), amber = Color.parseColor("#BA7517");

        p.setStyle(Paint.Style.FILL);
        p.setColor(aligned ? Color.parseColor("#E1F5EE") : Color.WHITE);
        c.drawCircle(0, 0, R, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f * d);
        p.setColor(aligned ? teal : Color.parseColor("#B4B2A9"));
        c.drawCircle(0, 0, R, p);
        p.setStrokeWidth(0.8f * d);
        p.setColor(Color.parseColor("#D3D1C7"));
        c.drawCircle(0, 0, R * 0.84f, p);

        for (int g = 0; g < 360; g += 5) {
            float L = (g % 30 == 0 ? 14 : g % 10 == 0 ? 9 : 5) * d;
            p.setStrokeWidth((g % 30 == 0 ? 1.8f : 0.9f) * d);
            p.setColor(g == 0 ? red : g % 30 == 0 ? ink : muted);
            float a = g + rot;
            c.drawLine(px(a, R), py(a, R), px(a, R - L), py(a, R - L), p);
            if (g % 30 == 0 && g % 90 != 0)
                text(c, String.valueOf(g), px(a, R - 26 * d), py(a, R - 26 * d), 11 * d, muted, false);
        }
        String[] card = {"K", "D", "G", "B"};
        for (int i = 0; i < 4; i++) {
            float a = i * 90 + rot;
            text(c, card[i], px(a, R + 18 * d), py(a, R + 18 * d), 18 * d, i == 0 ? red : ink, true);
        }

        float nr = R * 0.62f, sw = 9 * d;
        p.setStyle(Paint.Style.FILL);
        path.reset();
        path.moveTo(px(rot, nr), py(rot, nr));
        path.lineTo(px(rot - 90, sw), py(rot - 90, sw));
        path.lineTo(px(rot + 90, sw), py(rot + 90, sw));
        path.close();
        p.setColor(red);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(px(rot + 180, nr * 0.35f), py(rot + 180, nr * 0.35f));
        path.lineTo(px(rot - 90, sw), py(rot - 90, sw));
        path.lineTo(px(rot + 90, sw), py(rot + 90, sw));
        path.close();
        p.setColor(Color.parseColor("#B4B2A9"));
        c.drawPath(path, p);

        float qa = qibla + rot, ar = R * 0.28f;
        RectF oval = new RectF(-ar, -ar, ar, ar);
        p.setColor(Color.argb(40, 239, 159, 39));
        c.drawArc(oval, rot - 90, qibla, true, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * d);
        p.setColor(amber);
        c.drawArc(oval, rot - 90, qibla, false, p);

        float kr = R * 0.80f;
        p.setStrokeWidth(4.5f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(teal);
        c.drawLine(0, 0, px(qa, kr), py(qa, kr), p);
        p.setStrokeCap(Paint.Cap.BUTT);

        float ma = rot + qibla / 2f, lr = ar + 20 * d;
        float mx = px(ma, lr), my = py(ma, lr);
        String ang = String.format(new Locale("tr"), "%.1f°", qibla);
        tp.setTextSize(14 * d);
        float bw = tp.measureText(ang) / 2 + 8 * d;
        RectF box = new RectF(mx - bw, my - 12 * d, mx + bw, my + 12 * d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        c.drawRoundRect(box, 5 * d, 5 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        p.setColor(amber);
        c.drawRoundRect(box, 5 * d, 5 * d, p);
        text(c, ang, mx, my, 14 * d, amber, true);

        float tr = qa - 90;
        float nl = ((tr % 360) + 360) % 360;
        boolean flip = nl > 90 && nl < 270;
        if (flip) tr += 180;
        String ks1 = String.format(new Locale("tr"), "%,.0f km", km);
        tp.setTextSize(12.5f * d);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        float rc = 16 * d + tp.measureText(ks1) / 2;
        float dx = px(qa, rc), dy = py(qa, rc);
        c.save();
        c.rotate(tr, dx, dy);
        text(c, ks1, dx, dy + 11 * d, 12.5f * d, tealD, true);
        c.restore();

        float kx = px(qa, kr), ky = py(qa, kr), ks = 7 * d;
        c.save();
        c.rotate(qa, kx, ky);
        p.setStyle(Paint.Style.FILL);
        p.setColor(ink);
        c.drawRect(kx - ks, ky - ks, kx + ks, ky + ks, p);
        p.setColor(Color.parseColor("#EF9F27"));
        c.drawRect(kx - ks, ky - ks * 0.55f, kx + ks, ky - ks * 0.25f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * d);
        p.setColor(teal);
        c.drawRect(kx - ks, ky - ks, kx + ks, ky + ks, p);
        c.restore();
        tp.setTextSize(9.5f * d);
        float kw = tp.measureText("KABE");
        float rk = kr - ks - 5 * d - kw / 2;
        float lx = px(qa, rk), ly = py(qa, rk);
        c.save();
        c.rotate(tr, lx, ly);
        text(c, "KABE", lx, ly - 9 * d, 9.5f * d, tealD, true);
        c.restore();

        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        c.drawCircle(0, 0, 10 * d, p);
        p.setColor(Color.parseColor("#378ADD"));
        c.drawCircle(0, 0, 7 * d, p);

        if (!northUp) {
            path.reset();
            path.moveTo(0, -R + 2 * d);
            path.lineTo(-9 * d, -R - 12 * d);
            path.lineTo(9 * d, -R - 12 * d);
            path.close();
            p.setColor(aligned ? teal : ink);
            c.drawPath(path, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setColor(Color.parseColor("#378ADD"));
            float hr = R * 0.9f;
            c.drawLine(px(heading, 12 * d), py(heading, 12 * d), px(heading, hr), py(heading, hr), p);
        }
        c.restore();

        String yon = DIRS[Math.round(qibla / 22.5f) % 16];
        text(c, String.format(new Locale("tr"), "Kıble %.1f° (%s)   ·   Telefon %.0f°", qibla, yon, heading),
                w / 2f, 14 * d, 13 * d, ink, false);
    }
}
