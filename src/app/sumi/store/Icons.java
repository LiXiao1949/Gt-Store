package app.sumi.store;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Vector icons drawn with plain canvas primitives in a 24x24 box, so no drawable
 * resources (and therefore no aapt2) are needed.
 */
public final class Icons {

    private Icons() {
    }

    public static void draw(Canvas cv, String name, float size, int color, Paint p) {
        cv.save();
        float s = size / 24f;
        cv.scale(s, s);
        cv.translate(0, 0);
        p.setColor(color);
        p.setAntiAlias(true);
        p.setStyle(Paint.Style.FILL);
        switch (name) {
            case "home": {
                Path path = new Path();
                path.moveTo(12, 3.2f);
                path.lineTo(21, 10.4f);
                path.lineTo(21, 20.8f);
                path.lineTo(14.4f, 20.8f);
                path.lineTo(14.4f, 14.6f);
                path.lineTo(9.6f, 14.6f);
                path.lineTo(9.6f, 20.8f);
                path.lineTo(3, 20.8f);
                path.lineTo(3, 10.4f);
                path.close();
                cv.drawPath(path, p);
                break;
            }
            case "search": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawCircle(10.6f, 10.6f, 6.3f, p);
                cv.drawLine(15.3f, 15.3f, 20.4f, 20.4f, p);
                break;
            }
            case "grid": {
                float r = 2.6f;
                RectF[] rs = {new RectF(3.4f, 3.4f, 10.6f, 10.6f), new RectF(13.4f, 3.4f, 20.6f, 10.6f),
                        new RectF(3.4f, 13.4f, 10.6f, 20.6f), new RectF(13.4f, 13.4f, 20.6f, 20.6f)};
                for (RectF rr : rs) cv.drawRoundRect(rr, r, r, p);
                break;
            }
            case "tune": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(3.5f, 8f, 20.5f, 8f, p);
                cv.drawLine(3.5f, 16f, 20.5f, 16f, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(9f, 8f, 2.6f, p);
                cv.drawCircle(15.5f, 16f, 2.6f, p);
                break;
            }
            case "download": {
                Path path = new Path();
                path.moveTo(10.8f, 3.4f);
                path.lineTo(13.2f, 3.4f);
                path.lineTo(13.2f, 11.6f);
                path.lineTo(16.6f, 11.6f);
                path.lineTo(12f, 17.4f);
                path.lineTo(7.4f, 11.6f);
                path.lineTo(10.8f, 11.6f);
                path.close();
                cv.drawPath(path, p);
                RectF bar = new RectF(4f, 19f, 20f, 21f);
                cv.drawRoundRect(bar, 1f, 1f, p);
                break;
            }
            case "star":
            case "star_outline": {
                Path path = starPath();
                if (name.equals("star")) {
                    cv.drawPath(path, p);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1.8f);
                    p.setStrokeJoin(Paint.Join.ROUND);
                    cv.drawPath(path, p);
                }
                break;
            }
            case "sync":
            case "refresh": {
                // three-quarter arc plus a tangent arrow head, drawn from geometry so it
                // stays clean at any size
                float cx = 12f, cy = 12.2f, r = 7.4f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.BUTT);
                RectF oval = new RectF(cx - r, cy - r, cx + r, cy + r);
                cv.drawArc(oval, 45f, 270f, false, p);
                double endDeg = 315.0;
                double rad = Math.toRadians(endDeg);
                float px = (float) (cx + Math.cos(rad) * r);
                float py = (float) (cy + Math.sin(rad) * r);
                float tx = (float) -Math.sin(rad), ty = (float) Math.cos(rad);
                float nx = (float) Math.cos(rad), ny = (float) Math.sin(rad);
                Path head = new Path();
                head.moveTo(px + tx * 3.4f, py + ty * 3.4f);
                head.lineTo(px - tx * 1.6f + nx * 2.6f, py - ty * 1.6f + ny * 2.6f);
                head.lineTo(px - tx * 1.6f - nx * 2.6f, py - ty * 1.6f - ny * 2.6f);
                head.close();
                p.setStyle(Paint.Style.FILL);
                cv.drawPath(head, p);
                break;
            }
            case "share": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                cv.drawLine(8.4f, 10.6f, 15.6f, 7.2f, p);
                cv.drawLine(8.4f, 13.4f, 15.6f, 16.8f, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(6.2f, 12f, 2.6f, p);
                cv.drawCircle(17.8f, 5.8f, 2.6f, p);
                cv.drawCircle(17.8f, 18.2f, 2.6f, p);
                break;
            }
            case "open": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                Path path = new Path();
                path.moveTo(13.6f, 4.4f);
                path.lineTo(19.6f, 4.4f);
                path.lineTo(19.6f, 10.4f);
                cv.drawPath(path, p);
                cv.drawLine(19.6f, 4.4f, 12.4f, 11.6f, p);
                Path box = new Path();
                box.moveTo(17f, 14f);
                box.lineTo(17f, 19.6f);
                box.lineTo(4.4f, 19.6f);
                box.lineTo(4.4f, 7f);
                box.lineTo(10f, 7f);
                cv.drawPath(box, p);
                break;
            }
            case "more": {
                cv.drawCircle(12f, 5.4f, 1.9f, p);
                cv.drawCircle(12f, 12f, 1.9f, p);
                cv.drawCircle(12f, 18.6f, 1.9f, p);
                break;
            }
            case "more_horiz": {
                cv.drawCircle(5.4f, 12f, 1.9f, p);
                cv.drawCircle(12f, 12f, 1.9f, p);
                cv.drawCircle(18.6f, 12f, 1.9f, p);
                break;
            }
            case "back": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.1f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                Path path = new Path();
                path.moveTo(14.8f, 5.2f);
                path.lineTo(8f, 12f);
                path.lineTo(14.8f, 18.8f);
                cv.drawPath(path, p);
                break;
            }
            case "chevron": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                Path path = new Path();
                path.moveTo(9.4f, 5.6f);
                path.lineTo(15.8f, 12f);
                path.lineTo(9.4f, 18.4f);
                cv.drawPath(path, p);
                break;
            }
            case "close": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.1f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(6.2f, 6.2f, 17.8f, 17.8f, p);
                cv.drawLine(17.8f, 6.2f, 6.2f, 17.8f, p);
                break;
            }
            case "check": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.3f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                Path path = new Path();
                path.moveTo(4.8f, 12.6f);
                path.lineTo(9.8f, 17.4f);
                path.lineTo(19.2f, 6.6f);
                cv.drawPath(path, p);
                break;
            }
            case "add": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.1f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(12f, 4.8f, 12f, 19.2f, p);
                cv.drawLine(4.8f, 12f, 19.2f, 12f, p);
                break;
            }
            case "info": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                cv.drawCircle(12f, 12f, 8.4f, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(12f, 7.6f, 1.3f, p);
                RectF stem = new RectF(11f, 10.4f, 13f, 17.2f);
                cv.drawRoundRect(stem, 1f, 1f, p);
                break;
            }
            case "delete": {
                Path path = new Path();
                path.moveTo(6.4f, 7.4f);
                path.lineTo(17.6f, 7.4f);
                path.lineTo(16.6f, 20.2f);
                path.lineTo(7.4f, 20.2f);
                path.close();
                cv.drawPath(path, p);
                RectF lid = new RectF(4.6f, 4.4f, 19.4f, 6.2f);
                cv.drawRoundRect(lid, 0.8f, 0.8f, p);
                RectF knob = new RectF(9.4f, 2.6f, 14.6f, 4.2f);
                cv.drawRoundRect(knob, 0.8f, 0.8f, p);
                break;
            }
            case "copy": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                RectF back = new RectF(8.4f, 4.2f, 19.6f, 15.4f);
                cv.drawRoundRect(back, 2.4f, 2.4f, p);
                RectF front = new RectF(4.4f, 8.2f, 15.6f, 19.4f);
                cv.drawRoundRect(front, 2.4f, 2.4f, p);
                break;
            }
            case "sun": {
                cv.drawCircle(12f, 12f, 4.4f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float x1 = (float) (12 + Math.cos(a) * 7.4), y1 = (float) (12 + Math.sin(a) * 7.4);
                    float x2 = (float) (12 + Math.cos(a) * 9.6), y2 = (float) (12 + Math.sin(a) * 9.6);
                    cv.drawLine(x1, y1, x2, y2, p);
                }
                break;
            }
            case "moon": {
                Path path = new Path();
                path.moveTo(19.4f, 14.6f);
                path.cubicTo(18.2f, 19.4f, 13.4f, 21.6f, 9.4f, 20.2f);
                path.cubicTo(5.4f, 18.8f, 3.2f, 14f, 4.8f, 10f);
                path.cubicTo(6.2f, 6.4f, 9.8f, 4.2f, 13.4f, 4.2f);
                path.cubicTo(10.6f, 6.6f, 9.6f, 10.6f, 11.2f, 13.8f);
                path.cubicTo(12.4f, 16.2f, 15.4f, 16.6f, 19.4f, 14.6f);
                path.close();
                cv.drawPath(path, p);
                break;
            }
            case "translate": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.8f);
                p.setStrokeCap(Paint.Cap.ROUND);
                Path a = new Path();
                a.moveTo(4f, 6.4f);
                a.lineTo(13.4f, 6.4f);
                cv.drawPath(a, p);
                Path b = new Path();
                b.moveTo(8.6f, 4.4f);
                b.lineTo(8.6f, 6.4f);
                cv.drawPath(b, p);
                Path c = new Path();
                c.moveTo(11.4f, 6.4f);
                c.cubicTo(10.6f, 10.4f, 7.6f, 13f, 4.4f, 14.4f);
                cv.drawPath(c, p);
                Path d = new Path();
                d.moveTo(6.4f, 9.6f);
                d.cubicTo(7.6f, 12.2f, 10f, 13.8f, 13.4f, 14.4f);
                cv.drawPath(d, p);
                Path e = new Path();
                e.moveTo(13.6f, 20f);
                e.lineTo(16.6f, 12.4f);
                e.lineTo(19.6f, 20f);
                cv.drawPath(e, p);
                Path f = new Path();
                f.moveTo(14.8f, 17.4f);
                f.lineTo(18.4f, 17.4f);
                cv.drawPath(f, p);
                break;
            }
            case "folder": {
                Path path = new Path();
                path.moveTo(3.4f, 6.2f);
                path.lineTo(9.4f, 6.2f);
                path.lineTo(11.2f, 8.4f);
                path.lineTo(20.6f, 8.4f);
                path.lineTo(20.6f, 18.6f);
                path.lineTo(3.4f, 18.6f);
                path.close();
                cv.drawPath(path, p);
                break;
            }
            case "play": {
                Path path = new Path();
                path.moveTo(8.4f, 5.4f);
                path.lineTo(19f, 12f);
                path.lineTo(8.4f, 18.6f);
                path.close();
                cv.drawPath(path, p);
                break;
            }
            case "pause": {
                RectF l = new RectF(7.2f, 5.4f, 10.6f, 18.6f);
                RectF r = new RectF(13.4f, 5.4f, 16.8f, 18.6f);
                cv.drawRoundRect(l, 1.4f, 1.4f, p);
                cv.drawRoundRect(r, 1.4f, 1.4f, p);
                break;
            }
            case "sort": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(4f, 7f, 20f, 7f, p);
                cv.drawLine(4f, 12f, 14f, 12f, p);
                cv.drawLine(4f, 17f, 9f, 17f, p);
                break;
            }
            case "backup": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawArc(new RectF(4f, 6f, 20f, 20f), 190, 300, false, p);
                Path head = new Path();
                head.moveTo(7.2f, 4.6f);
                head.lineTo(3.6f, 9.8f);
                head.lineTo(9.4f, 10.4f);
                head.close();
                p.setStyle(Paint.Style.FILL);
                cv.drawPath(head, p);
                break;
            }
            case "bug": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                cv.drawRoundRect(new RectF(7.4f, 6.4f, 16.6f, 18.4f), 4.6f, 4.6f, p);
                cv.drawLine(12f, 4f, 12f, 6.4f, p);
                cv.drawLine(4f, 9f, 7.6f, 11f, p);
                cv.drawLine(20f, 9f, 16.4f, 11f, p);
                cv.drawLine(4f, 14.4f, 7.4f, 14.4f, p);
                cv.drawLine(20f, 14.4f, 16.6f, 14.4f, p);
                cv.drawLine(4.4f, 19.4f, 7.6f, 17.4f, p);
                cv.drawLine(19.6f, 19.4f, 16.4f, 17.4f, p);
                break;
            }
            case "palette": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.8f);
                Path path = new Path();
                path.moveTo(12f, 3.4f);
                path.cubicTo(6.8f, 3.4f, 3.4f, 7.2f, 3.4f, 12f);
                path.cubicTo(3.4f, 16.8f, 7f, 20.6f, 11.8f, 20.6f);
                path.cubicTo(13.4f, 20.6f, 14f, 19.6f, 13.4f, 18.4f);
                path.cubicTo(12.6f, 17f, 13.4f, 15.4f, 15.4f, 15.4f);
                path.lineTo(17.6f, 15.4f);
                path.cubicTo(19.6f, 15.4f, 20.6f, 13.6f, 20.6f, 11.4f);
                path.cubicTo(20.6f, 6.8f, 17f, 3.4f, 12f, 3.4f);
                path.close();
                cv.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(8.6f, 9.4f, 1.5f, p);
                cv.drawCircle(12.8f, 7.4f, 1.5f, p);
                cv.drawCircle(16.6f, 9.8f, 1.5f, p);
                break;
            }
            case "wifi": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawArc(new RectF(2.4f, 3f, 21.6f, 18f), 215, 110, false, p);
                cv.drawArc(new RectF(6.4f, 7.6f, 17.6f, 18.4f), 215, 110, false, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(12f, 17.4f, 1.7f, p);
                break;
            }
            case "clock": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.9f);
                cv.drawCircle(12f, 12f, 8.4f, p);
                cv.drawLine(12f, 7.2f, 12f, 12.4f, p);
                cv.drawLine(12f, 12.4f, 15.6f, 14.4f, p);
                break;
            }
            case "tag": {
                Path path = new Path();
                path.moveTo(4f, 4.6f);
                path.lineTo(11f, 4.6f);
                path.lineTo(20f, 13.6f);
                path.lineTo(13.2f, 20.4f);
                path.lineTo(4.2f, 11.4f);
                path.close();
                cv.drawPath(path, p);
                int ink = Core.isLight(color) ? Color.BLACK : Color.WHITE;
                p.setColor(Core.alpha(ink, 0.85f));
                cv.drawCircle(8.2f, 8.6f, 1.5f, p);
                break;
            }
            case "code": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                Path a = new Path();
                a.moveTo(9f, 6.4f);
                a.lineTo(3.4f, 12f);
                a.lineTo(9f, 17.6f);
                cv.drawPath(a, p);
                Path b = new Path();
                b.moveTo(15f, 6.4f);
                b.lineTo(20.6f, 12f);
                b.lineTo(15f, 17.6f);
                cv.drawPath(b, p);
                break;
            }
            case "arrow_down": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.1f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(12f, 4.4f, 12f, 18f, p);
                Path head = new Path();
                head.moveTo(6.6f, 12.8f);
                head.lineTo(12f, 18.4f);
                head.lineTo(17.4f, 12.8f);
                cv.drawPath(head, p);
                break;
            }
            case "external": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                cv.drawLine(13.4f, 5f, 19f, 5f, p);
                cv.drawLine(19f, 5f, 19f, 10.6f, p);
                cv.drawLine(19f, 5f, 11.6f, 12.4f, p);
                Path tail = new Path();
                tail.moveTo(17f, 14.4f);
                tail.lineTo(17f, 19f);
                tail.lineTo(5f, 19f);
                tail.lineTo(5f, 7f);
                tail.lineTo(9.6f, 7f);
                cv.drawPath(tail, p);
                break;
            }
            case "heart_outline": {
                Path path = new Path();
                path.moveTo(12f, 20f);
                path.cubicTo(4.4f, 15.2f, 3f, 10.4f, 5.6f, 7.6f);
                path.cubicTo(8f, 5.2f, 11.2f, 6.4f, 12f, 8.4f);
                path.cubicTo(12.8f, 6.4f, 16f, 5.2f, 18.4f, 7.6f);
                path.cubicTo(21f, 10.4f, 19.6f, 15.2f, 12f, 20f);
                path.close();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.8f);
                p.setStrokeJoin(Paint.Join.ROUND);
                cv.drawPath(path, p);
                break;
            }
            case "heart": {
                Path path = new Path();
                path.moveTo(12f, 20f);
                path.cubicTo(4.4f, 15.2f, 3f, 10.4f, 5.6f, 7.6f);
                path.cubicTo(8f, 5.2f, 11.2f, 6.4f, 12f, 8.4f);
                path.cubicTo(12.8f, 6.4f, 16f, 5.2f, 18.4f, 7.6f);
                path.cubicTo(21f, 10.4f, 19.6f, 15.2f, 12f, 20f);
                path.close();
                cv.drawPath(path, p);
                break;
            }
            default: {
                cv.drawCircle(12f, 12f, 6f, p);
                break;
            }
        }
        cv.restore();
    }

    public static Path starPath() {
        Path path = new Path();
        float cx = 12f, cy = 12.2f, outer = 8.9f, inner = 3.9f;
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            float r = (i % 2 == 0) ? outer : inner;
            float x = (float) (cx + Math.cos(angle) * r);
            float y = (float) (cy + Math.sin(angle) * r);
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        path.close();
        return path;
    }

    /** View that renders one icon. */
    public static final class IconView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private String name;
        private int color = 0xFF000000;
        private float sizeDp = 24f;

        public IconView(Context c, String name, int color, float sizeDp) {
            super(c);
            this.name = name;
            this.color = color;
            this.sizeDp = sizeDp;
        }

        public void setIcon(String name) {
            this.name = name;
            invalidate();
        }

        public void setIconColor(int color) {
            this.color = color;
            invalidate();
        }

        public void setIconSize(float dp) {
            this.sizeDp = dp;
            requestLayout();
        }

        @Override
        protected void onMeasure(int w, int h) {
            int px = Math.round(Core.dp(getContext(), sizeDp));
            setMeasuredDimension(px, px);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float px = Core.dp(getContext(), sizeDp);
            canvas.save();
            canvas.translate((getWidth() - px) / 2f, (getHeight() - px) / 2f);
            Icons.draw(canvas, name, px, color, paint);
            canvas.restore();
        }
    }
}
