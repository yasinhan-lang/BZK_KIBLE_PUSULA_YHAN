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

    final java.util.ArrayList<RectF> occ = new java.util.ArrayList<>();

    boolean hits(RectF r) {
        for (RectF o : occ) if (RectF.intersects(o, r)) return true;
        return false;
    }

    void occText(float cx, float cy, float deg, float tw, float th) {
        double rr = Math.toRadians(deg);
        float ux = (float) Math.cos(rr), uy = (float) Math.sin(rr);
        float hs = th / 2 + 2 * d;
        int n = Math.max(2, (int) Math.ceil(tw / th) + 1);
        for (int i = 0; i < n; i++) {
            float t = -tw / 2 + tw * i / (n - 1);
            float x = cx + ux * t, y = cy + uy * t;
            occ.add(new RectF(x - hs, y - hs, x + hs, y + hs));
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float R = Math.min(w, h) / 2f - 36 * d;
        c.save();
        c.translate(w / 2f, h / 2f);
        float rot = northUp ? 0 : -heading;
        int ink = Color.parseColor("#2C2C2A"), muted = Color.parseColor("#888780");
        int red = Color.parseColor("#E24B4A"), teal = Color.parseColor("#1D9E75");
        int tealD = Color.parseColor("#0F6E56"), amber = Color.parseColor("#BA7517");
        Locale trL = new Locale("tr");

        float qa = qibla + rot, ar = R * 0.28f, kr = R * 0.80f, ks = 7 * d;
        float tr = qa - 90;
        float nl = ((tr % 360) + 360) % 360;
        boolean flip = nl > 90 && nl < 270;
        if (flip) tr += 180;
        double trr = Math.toRadians(tr);
        float nx = (float) -Math.sin(trr), ny = (float) Math.cos(trr);

        occ.clear();
        String ks1 = String.format(trL, "%,.0f km", km);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextSize(12.5f * d);
        float dw = tp.measureText(ks1), dh = tp.descent() - tp.ascent();
        float rc = 16 * d + dw / 2;
        float dcx = px(qa, rc) + nx * 11 * d, dcy = py(qa, rc) + ny * 11 * d;
        occText(dcx, dcy, tr, dw, dh);

        tp.setTextSize(9.5f * d);
        float kw = tp.measureText("KABE"), kh = tp.descent() - tp.ascent();
        float rk = kr - ks - 5 * d - kw / 2;
        float lcx = px(qa, rk) - nx * 9 * d, lcy = py(qa, rk) - ny * 9 * d;
        occText(lcx, lcy, tr, kw, kh);

        float kx = px(qa, kr), ky = py(qa, kr);
        occ.add(new RectF(kx - ks * 1.5f, ky - ks * 1.5f, kx + ks * 1.5f, ky + ks * 1.5f));
        occ.add(new RectF(-12 * d, -12 * d, 12 * d, 12 * d));

        String ang = String.format(trL, "%.1f°", qibla);
        tp.setTextSize(14 * d);
        float bw = tp.measureText(ang) / 2 + 8 * d, bh = 12 * d;
        float ma = rot + qibla / 2f;
        RectF box = null;
        float[] radii = {ar + 20 * d, ar + 36 * d, ar + 52 * d, ar + 68 * d};
        float[] shifts = {0, 15, -15, 30, -30};
        outer:
        for (float sh : shifts) for (float rr : radii) {
            float mx = px(ma + sh, rr), my = py(ma + sh, rr);
            RectF b = new RectF(mx - bw, my - bh, mx + bw, my + bh);
            if (!hits(b) && b.left > -R && b.right < R && b.top > -R && b.bottom < R) { box = b; break outer; }
        }
        if (box == null) { float mx = px(ma, ar + 20 * d), my = py(ma, ar + 20 * d); box = new RectF(mx - bw, my - bh, mx + bw, my + bh); }
        occ.add(new RectF(box.left - 2 * d, box.top - 2 * d, box.right + 2 * d, box.bottom + 2 * d));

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

        tp.setTextSize(11 * d);
        float th = tp.descent() - tp.ascent();
        for (int g = 0; g < 360; g += 5) {
            float L = (g % 30 == 0 ? 14 : g % 10 == 0 ? 9 : 5) * d;
            p.setStrokeWidth((g % 30 == 0 ? 1.8f : 0.9f) * d);
            p.setColor(g == 0 ? red : g % 30 == 0 ? ink : muted);
            float a = g + rot;
            c.drawLine(px(a, R), py(a, R), px(a, R - L), py(a, R - L), p);
            if (g % 30 == 0 && g % 90 != 0) {
                String gs = String.valueOf(g);
                tp.setTextSize(11 * d);
                tp.setTypeface(Typeface.DEFAULT);
                float gw = tp.measureText(gs) / 2 + 1 * d;
                float gx = px(a, R - 26 * d), gy = py(a, R - 26 * d);
                if (!hits(new RectF(gx - gw, gy - th / 2, gx + gw, gy + th / 2)))
                    text(c, gs, gx, gy, 11 * d, muted, false);
            }
        }
        String[] card = {"K", "D", "G", "B"};
        for (int i = 0; i < 4; i++) {
            float a = i * 90 + rot;
            text(c, card[i], px(a, R + 21 * d), py(a, R + 21 * d), 18 * d, i == 0 ? red : ink, true);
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

        RectF oval = new RectF(-ar, -ar, ar, ar);
        p.setColor(Color.argb(40, 239, 159, 39));
        c.drawArc(oval, rot - 90, qibla, true, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * d);
        p.setColor(amber);
        c.drawArc(oval, rot - 90, qibla, false, p);

        p.setStrokeWidth(4.5f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(teal);
        c.drawLine(0, 0, kx, ky, p);
        p.setStrokeCap(Paint.Cap.BUTT);

        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        c.drawRoundRect(box, 5 * d, 5 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        p.setColor(amber);
        c.drawRoundRect(box, 5 * d, 5 * d, p);
        text(c, ang, box.centerX(), box.centerY(), 14 * d, amber, true);

        c.save();
        c.rotate(tr, dcx, dcy);
        text(c, ks1, dcx, dcy, 12.5f * d, tealD, true);
        c.restore();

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

        c.save();
        c.rotate(tr, lcx, lcy);
        text(c, "KABE", lcx, lcy, 9.5f * d, tealD, true);
        c.restore();

        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        c.drawCircle(0, 0, 10 * d, p);
        p.setColor(Color.parseColor("#378ADD"));
        c.drawCircle(0, 0, 7 * d, p);

        if (!northUp) {
            path.reset();
            path.moveTo(0, -R - 1 * d);
            path.lineTo(-7 * d, -R - 10 * d);
            path.lineTo(7 * d, -R - 10 * d);
            path.close();
            p.setColor(aligned ? teal : Color.parseColor("#378ADD"));
            c.drawPath(path, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setColor(Color.parseColor("#378ADD"));
            float hr = R * 0.9f;
            c.drawLine(px(heading, 12 * d), py(heading, 12 * d), px(heading, hr), py(heading, hr), p);
        }
        c.restore();
    }
}
