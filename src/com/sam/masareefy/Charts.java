package com.sam.masareefy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** رسوم بسيطة بالـCanvas، مفيش أي مكتبة خارجية. */
public final class Charts {

    public static final class Slice {
        public String label;
        public long value;
        public int color;

        public Slice(String label, long value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    public static class PieView extends View {
        private final List<Slice> slices = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private String centerTop = "";
        private String centerBottom = "";

        public PieView(Context ctx) {
            super(ctx);
        }

        public void setData(List<Slice> data, String top, String bottom) {
            slices.clear();
            if (data != null) slices.addAll(data);
            centerTop = top == null ? "" : top;
            centerBottom = bottom == null ? "" : bottom;
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int h = (int) (w * 0.62f);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            float size = Math.min(w, h) - 8;
            float cx = w / 2f;
            float cy = h / 2f;
            rect.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);

            long total = 0;
            for (Slice s : slices) total += s.value;

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(size * 0.19f);
            p.setColor(Ui.chip);
            c.drawArc(rect, 0, 360, false, p);

            if (total > 0) {
                float start = -90f;
                for (Slice s : slices) {
                    if (s.value <= 0) continue;
                    float sweep = 360f * ((float) s.value / (float) total);
                    p.setColor(s.color);
                    c.drawArc(rect, start, Math.max(sweep - 1.2f, 0.6f), false, p);
                    start += sweep;
                }
            }

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Ui.font(true));
            p.setColor(Ui.text);
            p.setTextSize(size * 0.115f);
            c.drawText(centerTop, cx, cy + size * 0.02f, p);
            p.setTypeface(Ui.font(false));
            p.setColor(Ui.muted);
            p.setTextSize(size * 0.075f);
            c.drawText(centerBottom, cx, cy + size * 0.13f, p);
        }
    }

    public static class BarView extends View {
        private final List<long[]> values = new ArrayList<>();
        private final List<String> labels = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public BarView(Context ctx) {
            super(ctx);
        }

        public void setData(List<long[]> vals, List<String> labs) {
            values.clear();
            labels.clear();
            if (vals != null) values.addAll(vals);
            if (labs != null) labels.addAll(labs);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            setMeasuredDimension(w, (int) (Ui.dp(getContext(), 150)));
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (values.isEmpty()) return;
            long max = 1;
            for (long[] v : values) max = Math.max(max, v[1]);

            int n = values.size();
            float slot = (float) w / n;
            float barW = slot * 0.52f;
            float baseY = h - Ui.dp(getContext(), 22);

            p.setTypeface(Ui.font(false));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(Ui.dp(getContext(), 9.5f));

            for (int i = 0; i < n; i++) {
                long val = values.get(i)[1];
                float bh = (baseY - Ui.dp(getContext(), 14)) * ((float) val / (float) max);
                if (val > 0) bh = Math.max(bh, Ui.dp(getContext(), 3));
                float left = i * slot + (slot - barW) / 2f;
                float top = baseY - bh;

                p.setColor(Ui.withAlpha(Ui.accent, 0x33));
                c.drawRoundRect(new RectF(left, baseY - 1, left + barW, baseY + 1), 4, 4, p);

                p.setColor(i == n - 1 ? Ui.accent : Ui.withAlpha(Ui.accent, 0x88));
                c.drawRoundRect(new RectF(left, top, left + barW, baseY), barW / 2f, barW / 2f, p);

                p.setColor(Ui.muted);
                if (i < labels.size()) {
                    c.drawText(labels.get(i), i * slot + slot / 2f, h - Ui.dp(getContext(), 6), p);
                }
            }
        }
    }

    public static class LineView extends View {
        private final List<Long> values = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public LineView(Context ctx) {
            super(ctx);
        }

        public void setData(List<Long> vals) {
            values.clear();
            if (vals != null) values.addAll(vals);
            invalidate();
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            setMeasuredDimension(w, Ui.dp(getContext(), 130));
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (values.size() < 2) return;

            long max = 1;
            for (Long v : values) max = Math.max(max, v);

            float padT = Ui.dp(getContext(), 12);
            float padB = Ui.dp(getContext(), 10);
            float usableH = h - padT - padB;
            float stepX = (float) w / (values.size() - 1);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 1));
            p.setColor(Ui.divider);
            for (int i = 1; i <= 3; i++) {
                float y = padT + usableH * i / 4f;
                c.drawLine(0, y, w, y, p);
            }

            android.graphics.Path path = new android.graphics.Path();
            for (int i = 0; i < values.size(); i++) {
                float x = i * stepX;
                float y = padT + usableH * (1f - (float) values.get(i) / (float) max);
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 2.2f));
            p.setColor(Ui.accent);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            c.drawPath(path, p);

            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < values.size(); i++) {
                float x = i * stepX;
                float y = padT + usableH * (1f - (float) values.get(i) / (float) max);
                if (values.get(i) > 0) {
                    p.setColor(Ui.accent);
                    c.drawCircle(x, y, Ui.dp(getContext(), 2.6f), p);
                }
            }
        }
    }

    private Charts() {}
}
