package com.shahin.music;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small line icons drawn with Canvas, matching the reference icon style. */
public class IconView extends View {
    public String type; public int color;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    public IconView(Context c, String type, int color) {
        super(c); this.type = type; this.color = color;
        paint.setColor(color); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
    }
    public void setColor(int c) { color = c; paint.setColor(c); invalidate(); }
    /** Polygon from Material-style 24x24 grid coordinates. */
    private Path poly(float cx, float cy, float u, float... pts) {
        Path path = new Path();
        for (int i = 0; i + 1 < pts.length; i += 2) {
            float x = cx + (pts[i] - 12f) * u, y = cy + (pts[i + 1] - 12f) * u;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close(); return path;
    }
    @Override protected void onDraw(Canvas cv) {
        // Padding-aware: glyph occupies the padded content box, so a
        // 48dp button with 13dp padding draws a 22dp glyph (v6 bug:
        // padding was ignored and every glyph rendered full-size).
        float w = Math.max(1, getWidth() - getPaddingLeft() - getPaddingRight());
        float h = Math.max(1, getHeight() - getPaddingTop() - getPaddingBottom());
        float u = Math.min(w, h) / 24f;
        float cx = getPaddingLeft() + w / 2f, cy = getPaddingTop() + h / 2f;
        paint.setColor(color);
        paint.setStrokeWidth(1.9f * u);
        Path p = new Path();
        switch (type) {
            case "menu":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = -1; i <= 1; i++) cv.drawLine(cx - 8*u, cy + i*5*u, cx + 8*u, cy + i*5*u, paint);
                break;
            case "refresh":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawArc(new RectF(cx-7*u, cy-7*u, cx+7*u, cy+7*u), -60, 300, false, paint);
                p.moveTo(cx+7*u, cy-7*u); p.lineTo(cx+7*u, cy-2*u); p.lineTo(cx+2*u, cy-4*u);
                cv.drawPath(p, paint); break;
            case "search":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx-2*u, cy-2*u, 6*u, paint);
                cv.drawLine(cx+2.5f*u, cy+2.5f*u, cx+8*u, cy+8*u, paint); break;
            case "home":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx, cy-9*u); p.lineTo(cx+9*u, cy-1*u); p.lineTo(cx+6*u, cy-1*u);
                p.lineTo(cx+6*u, cy+8*u); p.lineTo(cx+2*u, cy+8*u); p.lineTo(cx+2*u, cy+2*u);
                p.lineTo(cx-2*u, cy+2*u); p.lineTo(cx-2*u, cy+8*u); p.lineTo(cx-6*u, cy+8*u);
                p.lineTo(cx-6*u, cy-1*u); p.lineTo(cx-9*u, cy-1*u); p.close();
                cv.drawPath(p, paint); break;
            case "disc":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 8.5f*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, 2.6f*u, paint); break;
            case "note":
                paint.setStyle(Paint.Style.FILL);
                cv.drawRect(cx+2*u, cy-9*u, cx+4.4f*u, cy+4*u, paint);
                p.moveTo(cx+2*u, cy-9*u); p.lineTo(cx+9*u, cy-7*u); p.lineTo(cx+9*u, cy-3.5f*u);
                p.lineTo(cx+2*u, cy-5.5f*u); p.close(); cv.drawPath(p, paint);
                cv.drawOval(new RectF(cx-6*u, cy+2*u, cx+3*u, cy+8*u), paint); break;
            case "playlist":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 3; i++) cv.drawLine(cx-9*u, cy-6*u+i*5*u, cx+1*u, cy-6*u+i*5*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawRect(cx+5*u, cy-1*u, cx+7*u, cy+6*u, paint);
                cv.drawOval(new RectF(cx-1*u, cy+3*u, cx+6*u, cy+8*u), paint); break;
            case "artist":
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx-3*u, cy-4*u, 4.5f*u, paint);
                p.moveTo(cx-10*u, cy+9*u); p.arcTo(new RectF(cx-10*u, cy-1*u, cx+4*u, cy+13*u), 180, 180);
                p.close(); cv.drawPath(p, paint);
                cv.drawRect(cx+6*u, cy-2*u, cx+8*u, cy+5*u, paint);
                cv.drawOval(new RectF(cx+1*u, cy+3*u, cx+7*u, cy+8*u), paint); break;
            case "heart": case "heartFill":
                if (type.equals("heartFill")) paint.setStyle(Paint.Style.FILL);
                else paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx, cy+8*u);
                p.cubicTo(cx-12*u, cy-1*u, cx-7*u, cy-10*u, cx, cy-4*u);
                p.cubicTo(cx+7*u, cy-10*u, cx+12*u, cy-1*u, cx, cy+8*u);
                cv.drawPath(p, paint); break;
            case "history":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawArc(new RectF(cx-8*u, cy-8*u, cx+8*u, cy+8*u), 40, 290, false, paint);
                p.moveTo(cx-8*u, cy-3*u); p.lineTo(cx-8*u, cy+2*u); p.lineTo(cx-3*u, cy-1*u);
                cv.drawPath(p, paint);
                cv.drawLine(cx, cy, cx, cy-5*u, paint);
                cv.drawLine(cx, cy, cx+4*u, cy+2*u, paint); break;
            case "chart":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx-8*u, cy+5*u); p.lineTo(cx-2*u, cy-1*u); p.lineTo(cx+2*u, cy+2*u);
                p.lineTo(cx+8*u, cy-6*u); cv.drawPath(p, paint);
                p.reset(); p.moveTo(cx+3*u, cy-6*u); p.lineTo(cx+8*u, cy-6*u); p.lineTo(cx+8*u, cy-1*u);
                cv.drawPath(p, paint); break;
            case "shuffle":
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 10.59f,9.17f, 5.41f,4, 4,5.41f, 9.17f,10.59f), paint);
                cv.drawPath(poly(cx, cy, u, 14.5f,4, 16.54f,6.04f, 4,18.59f, 5.41f,20,
                        17.96f,7.46f, 20,9.5f, 20,4), paint);
                cv.drawPath(poly(cx, cy, u, 14.83f,13.41f, 13.42f,14.82f, 16.54f,17.96f,
                        14.5f,20, 20,20, 20,14.5f, 17.96f,16.54f), paint);
                break;
            case "play":
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 8,5, 19,12, 8,19), paint); break;
            case "pause":
                paint.setStyle(Paint.Style.FILL);
                cv.drawRect(cx-6.5f*u, cy-7*u, cx-2.2f*u, cy+7*u, paint);
                cv.drawRect(cx+2.2f*u, cy-7*u, cx+6.5f*u, cy+7*u, paint); break;
            case "next":
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 6,6, 16,12, 6,18), paint);
                cv.drawRect(cx+4.6f*u, cy-6*u, cx+7.2f*u, cy+6*u, paint); break;
            case "prev":
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 18,6, 8,12, 18,18), paint);
                cv.drawRect(cx-7.2f*u, cy-6*u, cx-4.6f*u, cy+6*u, paint); break;
            case "dots":
                paint.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) cv.drawCircle(cx, cy + i*6*u, 1.7f*u, paint);
                break;
            case "arrow":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(cx-8*u, cy, cx+7*u, cy, paint);
                p.moveTo(cx+2*u, cy-5*u); p.lineTo(cx+8*u, cy); p.lineTo(cx+2*u, cy+5*u);
                cv.drawPath(p, paint); break;
            case "back":
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 20,11, 7.83f,11, 13.42f,5.41f, 12,4,
                        4,12, 12,20, 13.41f,18.59f, 7.83f,13, 20,13), paint);
                break;
            case "stats":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx-10*u, cy); p.lineTo(cx-5*u, cy); p.lineTo(cx-2*u, cy-7*u);
                p.lineTo(cx+2*u, cy+7*u); p.lineTo(cx+5*u, cy); p.lineTo(cx+10*u, cy);
                cv.drawPath(p, paint); break;
            case "settings":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 3.2f*u, paint);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    cv.drawLine(cx + (float)Math.cos(a)*5.5f*u, cy + (float)Math.sin(a)*5.5f*u,
                                cx + (float)Math.cos(a)*8.5f*u, cy + (float)Math.sin(a)*8.5f*u, paint);
                } break;
            case "info":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 8.5f*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy-4*u, 1.4f*u, paint);
                cv.drawRect(cx-1*u, cy-1*u, cx+1*u, cy+5*u, paint); break;
            case "library":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawRect(cx-9*u, cy-8*u, cx+5*u, cy+8*u, paint);
                cv.drawLine(cx+5*u, cy-5*u, cx+9*u, cy-5*u, paint);
                cv.drawLine(cx+9*u, cy-5*u, cx+9*u, cy+8*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawRect(cx-1*u, cy-5*u, cx+1*u, cy+2*u, paint);
                cv.drawOval(new RectF(cx-6*u, cy, cx, cy+5*u), paint); break;
            case "grid":
                paint.setStyle(Paint.Style.FILL);
                for (int r = 0; r < 2; r++) for (int c2 = 0; c2 < 2; c2++)
                    cv.drawRect(cx + (-8 + c2*9)*u, cy + (-8 + r*9)*u,
                                cx + (-1 + c2*9)*u, cy + (-1 + r*9)*u, paint);
                break;
            case "list":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 3; i++) {
                    cv.drawLine(cx-3*u, cy-6*u+i*6*u, cx+9*u, cy-6*u+i*6*u, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx-7*u, cy-6*u+i*6*u, 1.4f*u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                } break;
            case "palette":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 8.5f*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx-4*u, cy-3*u, 1.6f*u, paint);
                cv.drawCircle(cx+1*u, cy-5*u, 1.6f*u, paint);
                cv.drawCircle(cx+5*u, cy-1*u, 1.6f*u, paint);
                cv.drawCircle(cx-5*u, cy+2*u, 1.6f*u, paint); break;
            case "image":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawRect(cx-9*u, cy-7*u, cx+9*u, cy+7*u, paint);
                p.moveTo(cx-9*u, cy+7*u); p.lineTo(cx-3*u, cy-1*u); p.lineTo(cx+1*u, cy+3*u);
                p.lineTo(cx+4*u, cy); p.lineTo(cx+9*u, cy+7*u); cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx-5*u, cy-3.5f*u, 1.6f*u, paint); break;
            case "backup":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx-6*u, cy+6*u); p.arcTo(new RectF(cx-10*u, cy-2*u, cx-1*u, cy+7*u), 90, 180);
                p.arcTo(new RectF(cx-4*u, cy-8*u, cx+7*u, cy+3*u), 180, 160);
                p.arcTo(new RectF(cx+2*u, cy-3*u, cx+10*u, cy+6*u), 270, 180);
                p.lineTo(cx-6*u, cy+6*u); cv.drawPath(p, paint);
                cv.drawLine(cx, cy+3*u, cx, cy-4*u, paint);
                p.reset(); p.moveTo(cx-3*u, cy-1*u); p.lineTo(cx, cy-4*u); p.lineTo(cx+3*u, cy-1*u);
                cv.drawPath(p, paint); break;
            case "tune":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 3; i++) {
                    float y = cy - 6*u + i*6*u;
                    cv.drawLine(cx-9*u, y, cx+9*u, y, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx + (-4 + i*4)*u, y, 2.2f*u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                } break;
            case "sun":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 4.5f*u, paint);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    cv.drawLine(cx + (float)Math.cos(a)*6.5f*u, cy + (float)Math.sin(a)*6.5f*u,
                                cx + (float)Math.cos(a)*9*u, cy + (float)Math.sin(a)*9*u, paint);
                } break;
            case "moon":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx+7.5f*u, cy-8*u);
                p.arcTo(new RectF(cx-8.5f*u, cy-9*u, cx+8.5f*u, cy+9*u), -58, 255);
                p.arcTo(new RectF(cx-2.5f*u, cy-8*u, cx+11.5f*u, cy+8*u), 122, -222);
                p.close(); cv.drawPath(p, paint); break;
            case "download":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(cx, cy-8*u, cx, cy+4*u, paint);
                cv.drawLine(cx-4.5f*u, cy-0.5f*u, cx, cy+4*u, paint);
                cv.drawLine(cx+4.5f*u, cy-0.5f*u, cx, cy+4*u, paint);
                cv.drawLine(cx-7*u, cy+8*u, cx+7*u, cy+8*u, paint); break;
            case "exit":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(cx-2*u, cy-8*u, cx-7*u, cy-8*u, paint);
                cv.drawLine(cx-7*u, cy-8*u, cx-7*u, cy+8*u, paint);
                cv.drawLine(cx-7*u, cy+8*u, cx-2*u, cy+8*u, paint);
                cv.drawLine(cx-3*u, cy, cx+7*u, cy, paint);
                cv.drawLine(cx+3.5f*u, cy-3.5f*u, cx+7*u, cy, paint);
                cv.drawLine(cx+3.5f*u, cy+3.5f*u, cx+7*u, cy, paint); break;
            case "share":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx-6*u, cy, 3*u, paint);
                cv.drawCircle(cx+6*u, cy-6.5f*u, 3*u, paint);
                cv.drawCircle(cx+6*u, cy+6.5f*u, 3*u, paint);
                cv.drawLine(cx-3.4f*u, cy-1.6f*u, cx+3.4f*u, cy-5*u, paint);
                cv.drawLine(cx-3.4f*u, cy+1.6f*u, cx+3.4f*u, cy+5*u, paint);
                break;
            case "timer":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy+1*u, 7.5f*u, paint);
                cv.drawLine(cx, cy+1*u, cx, cy-4*u, paint);
                cv.drawLine(cx, cy+1*u, cx+3.5f*u, cy+3*u, paint);
                cv.drawLine(cx-3*u, cy-9*u, cx+3*u, cy-9*u, paint);
                cv.drawLine(cx, cy-9*u, cx, cy-6.5f*u, paint);
                break;
            case "lyrics":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawRoundRect(new RectF(cx-3.2f*u, cy-9*u, cx+3.2f*u, cy+2*u),
                        3.2f*u, 3.2f*u, paint);
                p.moveTo(cx-6.5f*u, cy-1*u);
                p.arcTo(new RectF(cx-6.5f*u, cy-5*u, cx+6.5f*u, cy+6*u), 180, -180);
                cv.drawPath(p, paint);
                cv.drawLine(cx, cy+5.5f*u, cx, cy+9*u, paint);
                cv.drawLine(cx-4*u, cy+9*u, cx+4*u, cy+9*u, paint);
                break;
            case "language":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 8.5f*u, paint);
                cv.drawOval(new RectF(cx-4*u, cy-8.5f*u, cx+4*u, cy+8.5f*u), paint);
                cv.drawLine(cx-8.5f*u, cy, cx+8.5f*u, cy, paint);
                cv.drawLine(cx-7.4f*u, cy-4.2f*u, cx+7.4f*u, cy-4.2f*u, paint);
                cv.drawLine(cx-7.4f*u, cy+4.2f*u, cx+7.4f*u, cy+4.2f*u, paint);
                break;
            case "facebook":
                paint.setStyle(Paint.Style.FILL);
                paint.setTextSize(19f*u); paint.setFakeBoldText(true);
                paint.setTextAlign(Paint.Align.CENTER);
                cv.drawText("f", cx+0.5f*u, cy+7.5f*u, paint);
                paint.setFakeBoldText(false);
                break;
            case "sliders":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 3; i++) {
                    float x = cx - 6*u + i*6*u;
                    cv.drawLine(x, cy-8*u, x, cy+8*u, paint);
                    paint.setStyle(Paint.Style.FILL);
                    cv.drawCircle(x, cy + (-3 + i*3)*u, 2.3f*u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                } break;
            case "dotsH":
                paint.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) cv.drawCircle(cx + i*6*u, cy, 1.7f*u, paint);
                break;
            case "lyricsQuote":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx-8*u, cy-7*u); p.lineTo(cx+8*u, cy-7*u);
                p.lineTo(cx+8*u, cy+4*u); p.lineTo(cx-2*u, cy+4*u);
                p.lineTo(cx-6*u, cy+8*u); p.lineTo(cx-6*u, cy+4*u);
                p.lineTo(cx-8*u, cy+4*u); p.close(); cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setTextSize(10.5f*u); paint.setFakeBoldText(true);
                paint.setTextAlign(Paint.Align.CENTER);
                cv.drawText("\u201C", cx, cy+3.4f*u, paint);
                paint.setFakeBoldText(false);
                break;

            case "globe":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, 8.5f*u, paint);
                cv.drawOval(new RectF(cx-4*u, cy-8.5f*u, cx+4*u, cy+8.5f*u), paint);
                cv.drawLine(cx-8.5f*u, cy, cx+8.5f*u, cy, paint);
                cv.drawLine(cx-7.4f*u, cy-4.2f*u, cx+7.4f*u, cy-4.2f*u, paint);
                cv.drawLine(cx-7.4f*u, cy+4.2f*u, cx+7.4f*u, cy+4.2f*u, paint);
                break;
            case "github":
                // Octocat-style mark drawn originally: ears, round head,
                // body and curled tail, all one silhouette.
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx-6.2f*u, cy-9*u); p.lineTo(cx-2.2f*u, cy-6.2f*u);
                p.lineTo(cx-6.8f*u, cy-3.4f*u); p.close(); cv.drawPath(p, paint);
                p.reset();
                p.moveTo(cx+6.2f*u, cy-9*u); p.lineTo(cx+2.2f*u, cy-6.2f*u);
                p.lineTo(cx+6.8f*u, cy-3.4f*u); p.close(); cv.drawPath(p, paint);
                cv.drawOval(new RectF(cx-6.8f*u, cy-7.2f*u, cx+6.8f*u, cy+4.6f*u), paint);
                p.reset();
                p.moveTo(cx-4.6f*u, cy+2.6f*u); p.lineTo(cx+4.6f*u, cy+2.6f*u);
                p.lineTo(cx+4.6f*u, cy+9*u); p.lineTo(cx+1.7f*u, cy+9*u);
                p.lineTo(cx+1.7f*u, cy+5.6f*u); p.lineTo(cx-1.7f*u, cy+5.6f*u);
                p.lineTo(cx-1.7f*u, cy+9*u); p.lineTo(cx-4.6f*u, cy+9*u);
                p.close(); cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.4f*u);
                p.reset();
                p.moveTo(cx+4.4f*u, cy+6.8f*u);
                p.cubicTo(cx+8.6f*u, cy+7.4f*u, cx+9.4f*u, cy+2.8f*u, cx+7.2f*u, cy+0.6f*u);
                cv.drawPath(p, paint);
                break;
            case "code":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx-4.5f*u, cy-6*u); p.lineTo(cx-9*u, cy); p.lineTo(cx-4.5f*u, cy+6*u);
                cv.drawPath(p, paint); p.reset();
                p.moveTo(cx+4.5f*u, cy-6*u); p.lineTo(cx+9*u, cy); p.lineTo(cx+4.5f*u, cy+6*u);
                cv.drawPath(p, paint);
                cv.drawLine(cx+2*u, cy-7.5f*u, cx-2*u, cy+7.5f*u, paint);
                break;
            case "external":
                paint.setStyle(Paint.Style.STROKE);
                p.moveTo(cx+1*u, cy-7.5f*u); p.lineTo(cx-7.5f*u, cy-7.5f*u);
                p.lineTo(cx-7.5f*u, cy+7.5f*u); p.lineTo(cx+7.5f*u, cy+7.5f*u);
                p.lineTo(cx+7.5f*u, cy-1*u); cv.drawPath(p, paint);
                cv.drawLine(cx-1.5f*u, cy+1.5f*u, cx+7.5f*u, cy-7.5f*u, paint);
                p.reset(); p.moveTo(cx+2.5f*u, cy-7.5f*u); p.lineTo(cx+7.5f*u, cy-7.5f*u);
                p.lineTo(cx+7.5f*u, cy-2.5f*u); cv.drawPath(p, paint);
                break;
            case "plus":
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.3f*u);
                cv.drawLine(cx-6.5f*u, cy, cx+6.5f*u, cy, paint);
                cv.drawLine(cx, cy-6.5f*u, cx, cy+6.5f*u, paint);
                break;
            case "x":
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.2f*u);
                cv.drawLine(cx-5.5f*u, cy-5.5f*u, cx+5.5f*u, cy+5.5f*u, paint);
                cv.drawLine(cx+5.5f*u, cy-5.5f*u, cx-5.5f*u, cy+5.5f*u, paint);
                break;
            case "check":
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.6f*u);
                p.moveTo(cx-7.5f*u, cy+0.5f*u); p.lineTo(cx-2.5f*u, cy+5.5f*u);
                p.lineTo(cx+7.5f*u, cy-5.5f*u); cv.drawPath(p, paint);
                break;
            case "chevDown":
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.4f*u);
                p.moveTo(cx-6.5f*u, cy-3*u); p.lineTo(cx, cy+3.5f*u);
                p.lineTo(cx+6.5f*u, cy-3*u); cv.drawPath(p, paint);
                break;
            case "crown":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx-8.5f*u, cy+5.5f*u); p.lineTo(cx-9.5f*u, cy-4.5f*u);
                p.lineTo(cx-4*u, cy-0.5f*u); p.lineTo(cx, cy-7.5f*u);
                p.lineTo(cx+4*u, cy-0.5f*u); p.lineTo(cx+9.5f*u, cy-4.5f*u);
                p.lineTo(cx+8.5f*u, cy+5.5f*u); p.close(); cv.drawPath(p, paint);
                cv.drawRect(cx-8.5f*u, cy+7*u, cx+8.5f*u, cy+8.8f*u, paint);
                break;
            case "folder":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx-9*u, cy-6.5f*u); p.lineTo(cx-3*u, cy-6.5f*u);
                p.lineTo(cx-0.5f*u, cy-3.5f*u); p.lineTo(cx+9*u, cy-3.5f*u);
                p.lineTo(cx+9*u, cy+7*u); p.lineTo(cx-9*u, cy+7*u); p.close();
                cv.drawPath(p, paint);
                break;
            case "eq":
                paint.setStyle(Paint.Style.FILL);
                float[] bh = {7f, 12f, 9f, 14f};
                for (int i = 0; i < 4; i++) {
                    float x = cx - 7.5f*u + i*4.4f*u;
                    cv.drawRoundRect(new RectF(x, cy + (8f-bh[i])*u, x + 2.7f*u, cy + 8*u),
                            1.3f*u, 1.3f*u, paint);
                }
                break;
            case "gauge":
                paint.setStyle(Paint.Style.STROKE);
                cv.drawArc(new RectF(cx-8.5f*u, cy-7*u, cx+8.5f*u, cy+9*u), 180, 180, false, paint);
                cv.drawLine(cx-8.5f*u, cy+1*u, cx-5.5f*u, cy+1*u, paint);
                cv.drawLine(cx+8.5f*u, cy+1*u, cx+5.5f*u, cy+1*u, paint);
                cv.drawLine(cx, cy+1*u, cx+4.8f*u, cy-4.2f*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy+1*u, 1.8f*u, paint);
                cv.drawRect(cx-8.5f*u, cy+5.5f*u, cx+8.5f*u, cy+7.2f*u, paint);
                break;
            case "sparkle":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx, cy-9.5f*u);
                p.cubicTo(cx+1.2f*u, cy-3.5f*u, cx+3.5f*u, cy-1.2f*u, cx+9.5f*u, cy);
                p.cubicTo(cx+3.5f*u, cy+1.2f*u, cx+1.2f*u, cy+3.5f*u, cx, cy+9.5f*u);
                p.cubicTo(cx-1.2f*u, cy+3.5f*u, cx-3.5f*u, cy+1.2f*u, cx-9.5f*u, cy);
                p.cubicTo(cx-3.5f*u, cy-1.2f*u, cx-1.2f*u, cy-3.5f*u, cx, cy-9.5f*u);
                p.close(); cv.drawPath(p, paint);
                break;
            case "queue":
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 3; i++)
                    cv.drawLine(cx-9*u, cy-7*u+i*5.5f*u, cx+1*u, cy-7*u+i*5.5f*u, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(poly(cx, cy, u, 14,13, 22,18.5f, 14,24), paint);
                break;
            case "repeat": case "repeatOne":
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.3f*u);
                cv.drawArc(new RectF(cx-8*u, cy-6.5f*u, cx+8*u, cy+6.5f*u), 200, 245, false, paint);
                p.moveTo(cx+3.2f*u, cy-9.6f*u); p.lineTo(cx+8.2f*u, cy-5.4f*u);
                p.lineTo(cx+3.4f*u, cy-1.8f*u); cv.drawPath(p, paint); p.reset();
                cv.drawArc(new RectF(cx-8*u, cy-6.5f*u, cx+8*u, cy+6.5f*u), 20, 245, false, paint);
                p.moveTo(cx-3.2f*u, cy+9.6f*u); p.lineTo(cx-8.2f*u, cy+5.4f*u);
                p.lineTo(cx-3.4f*u, cy+1.8f*u); cv.drawPath(p, paint);
                if (type.equals("repeatOne")) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setTextSize(9.5f*u); paint.setFakeBoldText(true);
                    paint.setTextAlign(Paint.Align.CENTER);
                    cv.drawText("1", cx, cy+3.4f*u, paint);
                    paint.setFakeBoldText(false);
                }
                break;
            case "volume":
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx-8.5f*u, cy-3*u); p.lineTo(cx-4.5f*u, cy-3*u);
                p.lineTo(cx+1.5f*u, cy-8*u); p.lineTo(cx+1.5f*u, cy+8*u);
                p.lineTo(cx-4.5f*u, cy+3*u); p.lineTo(cx-8.5f*u, cy+3*u);
                p.close(); cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawArc(new RectF(cx-1*u, cy-5*u, cx+7*u, cy+5*u), -55, 110, false, paint);
                cv.drawArc(new RectF(cx-1*u, cy-8.5f*u, cx+10*u, cy+8.5f*u), -55, 110, false, paint);
                break;
            default:
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, 4*u, paint);
        }
    }
}
