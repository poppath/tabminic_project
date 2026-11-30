package com.poppath.tabmini.dashboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/** Cute black-and-white doodles drawn with Canvas (e-ink friendly, no images needed). */
final class Doodles {
    private Doodles() {}

    static final int SUN = 0, CLOUD = 1, RAIN = 2, STORM = 3, FOG = 4, MOON = 5;

    /** Rounded white card with a thick black border. */
    static GradientDrawable card() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setStroke(4, Color.BLACK);
        g.setCornerRadius(28);
        return g;
    }

    private static Paint stroke(float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(Color.BLACK);
        return p;
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static void face(Canvas c, float cx, float cy, float r, boolean happy) {
        Paint f = fill(Color.BLACK);
        c.drawCircle(cx - r * 0.35f, cy - r * 0.1f, r * 0.09f, f);
        c.drawCircle(cx + r * 0.35f, cy - r * 0.1f, r * 0.09f, f);
        Path m = new Path();
        RectF o = new RectF(cx - r * 0.2f, cy + (happy ? -r * 0.05f : r * 0.15f),
                cx + r * 0.2f, cy + (happy ? r * 0.35f : r * 0.4f));
        if (happy) m.addArc(o, 20, 140); else m.addArc(o, 200, 140);
        c.drawPath(m, stroke(r * 0.07f));
    }

    private static void cloud(Canvas c, float x, float y, float s) {
        // Outline trick: draw every shape in black slightly larger, then in white.
        float o = s * 0.035f;
        Paint black = fill(Color.BLACK);
        Paint white = fill(Color.WHITE);
        for (int pass = 0; pass < 2; pass++) {
            Paint p = pass == 0 ? black : white;
            float g = pass == 0 ? o : 0;
            c.drawCircle(x + s * 0.28f, y + s * 0.58f, s * 0.2f + g, p);
            c.drawCircle(x + s * 0.5f, y + s * 0.42f, s * 0.26f + g, p);
            c.drawCircle(x + s * 0.74f, y + s * 0.58f, s * 0.19f + g, p);
            c.drawRect(x + s * 0.28f, y + s * 0.5f - g, x + s * 0.74f, y + s * 0.77f + g, p);
        }
        face(c, x + s * 0.5f, y + s * 0.52f, s * 0.2f, true);
    }

    /** Weather icon for an Open-Meteo weather code. */
    static class WeatherIcon extends View {
        private final int type;

        WeatherIcon(Context ctx, int type) {
            super(ctx);
            this.type = type;
        }

        static int typeFor(int code) {
            if (code == 0) return SUN;
            if (code <= 3) return CLOUD;
            if (code <= 48) return FOG;
            if (code <= 82) return RAIN;
            return STORM;
        }

        @Override
        protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            Paint line = stroke(s * 0.05f);
            if (type == SUN) {
                float cx = s / 2, cy = s / 2, r = s * 0.22f;
                c.drawCircle(cx, cy, r, fill(Color.WHITE));
                c.drawCircle(cx, cy, r, line);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    c.drawLine((float) (cx + Math.cos(a) * r * 1.35f), (float) (cy + Math.sin(a) * r * 1.35f),
                            (float) (cx + Math.cos(a) * r * 1.9f), (float) (cy + Math.sin(a) * r * 1.9f), line);
                }
                face(c, cx, cy, r, true);
            } else if (type == MOON) {
                c.drawCircle(s / 2, s / 2, s * 0.3f, line);
                face(c, s / 2, s / 2, s * 0.3f, true);
            } else {
                cloud(c, 0, -s * 0.05f, s);
                if (type == RAIN || type == STORM) {
                    for (int i = 0; i < 3; i++) {
                        float x = s * (0.35f + i * 0.17f);
                        c.drawLine(x, s * 0.78f, x - s * 0.05f, s * 0.92f, line);
                    }
                }
                if (type == STORM) {
                    Path z = new Path();
                    z.moveTo(s * 0.55f, s * 0.7f);
                    z.lineTo(s * 0.47f, s * 0.82f);
                    z.lineTo(s * 0.54f, s * 0.82f);
                    z.lineTo(s * 0.46f, s * 0.95f);
                    c.drawPath(z, line);
                }
                if (type == FOG) {
                    c.drawLine(s * 0.2f, s * 0.85f, s * 0.8f, s * 0.85f, line);
                    c.drawLine(s * 0.3f, s * 0.93f, s * 0.9f, s * 0.93f, line);
                }
            }
        }
    }

    /** Horizontal percent bar: black frame, black fill proportional to percent. */
    static class Bar extends View {
        private final float pct;

        Bar(Context ctx, float pct) {
            super(ctx);
            this.pct = Math.max(0, Math.min(100, pct));
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), sw = 4;
            RectF frame = new RectF(sw / 2, sw / 2, w - sw / 2, h - sw / 2);
            c.drawRoundRect(frame, h / 2, h / 2, fill(Color.WHITE));
            if (pct > 0) {
                c.save();
                Path clip = new Path();
                clip.addRoundRect(frame, h / 2, h / 2, Path.Direction.CW);
                c.clipPath(clip);
                c.drawRect(0, 0, w * pct / 100f, h, fill(Color.BLACK));
                c.restore();
            }
            c.drawRoundRect(frame, h / 2, h / 2, stroke(sw));
        }
    }

    /** Cat mascot that greets you; ears, whiskers, smile. */
    static class Mascot extends View {
        Mascot(Context ctx) {
            super(ctx);
        }

        @Override
        protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            float cx = s / 2, cy = s * 0.58f, r = s * 0.36f;
            Paint line = stroke(s * 0.045f);
            Paint white = fill(Color.WHITE);
            Paint black = fill(Color.BLACK);
            // ears
            for (int side = -1; side <= 1; side += 2) {
                Path e = new Path();
                e.moveTo(cx + side * r * 0.95f, cy - r * 0.2f);
                e.lineTo(cx + side * r * 0.75f, cy - r * 1.25f);
                e.lineTo(cx + side * r * 0.1f, cy - r * 0.9f);
                c.drawPath(e, white);
                c.drawPath(e, line);
                Path in = new Path();
                in.moveTo(cx + side * r * 0.75f, cy - r * 0.55f);
                in.lineTo(cx + side * r * 0.68f, cy - r * 0.95f);
                in.lineTo(cx + side * r * 0.35f, cy - r * 0.78f);
                c.drawPath(in, black);
            }
            c.drawCircle(cx, cy, r, white);
            c.drawCircle(cx, cy, r, line);
            // eyes
            c.drawCircle(cx - r * 0.4f, cy - r * 0.1f, r * 0.11f, black);
            c.drawCircle(cx + r * 0.4f, cy - r * 0.1f, r * 0.11f, black);
            // nose + mouth
            Path n = new Path();
            n.moveTo(cx - r * 0.1f, cy + r * 0.1f);
            n.lineTo(cx + r * 0.1f, cy + r * 0.1f);
            n.lineTo(cx, cy + r * 0.22f);
            n.close();
            c.drawPath(n, black);
            Path m = new Path();
            m.addArc(new RectF(cx - r * 0.25f, cy + r * 0.2f, cx, cy + r * 0.5f), 0, 160);
            m.addArc(new RectF(cx, cy + r * 0.2f, cx + r * 0.25f, cy + r * 0.5f), 20, 160);
            c.drawPath(m, stroke(s * 0.03f));
            // whiskers
            Paint w = stroke(s * 0.025f);
            for (int side = -1; side <= 1; side += 2) {
                c.drawLine(cx + side * r * 0.55f, cy + r * 0.15f, cx + side * r * 1.2f, cy + r * 0.05f, w);
                c.drawLine(cx + side * r * 0.55f, cy + r * 0.3f, cx + side * r * 1.2f, cy + r * 0.35f, w);
            }
        }
    }
}
