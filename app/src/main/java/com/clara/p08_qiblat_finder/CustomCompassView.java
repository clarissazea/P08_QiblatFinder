package com.clara.p08_qiblat_finder;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Custom Canvas View rendering a premium glassmorphic digital compass
 * with dynamic Qibla marker, fixed device heading reference, and neon green alignment glow.
 */
public class CustomCompassView extends View {

    private float headingDegrees = 0f;
    private float qiblaAzimuth = 295.2f;
    private float toleranceDegrees = 5.0f;
    private boolean isSimulationMode = false;

    // Paints
    private Paint outerRingPaint;
    private Paint outerGlowPaint;
    private Paint innerBgPaint;
    private Paint majorTickPaint;
    private Paint minorTickPaint;
    private Paint textPaint;
    private Paint northTextPaint;
    private Paint qiblaMarkerPaint;
    private Paint qiblaTextPaint;
    private Paint pointerPaint;
    private Paint centerTextLargePaint;
    private Paint centerTextSmallPaint;
    private Paint alignedRingPaint;
    private Paint alignedGlowPaint;

    private ValueAnimator headingAnimator;

    public CustomCompassView(Context context) {
        super(context);
        init();
    }

    public CustomCompassView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CustomCompassView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // Enable hardware acceleration for smooth blur/shadows if supported
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        outerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        outerRingPaint.setStyle(Paint.Style.STROKE);
        outerRingPaint.setStrokeWidth(6f);
        outerRingPaint.setColor(Color.parseColor("#3300FF87"));

        outerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        outerGlowPaint.setStyle(Paint.Style.STROKE);
        outerGlowPaint.setStrokeWidth(16f);
        outerGlowPaint.setColor(Color.parseColor("#1F00FF87"));

        alignedRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        alignedRingPaint.setStyle(Paint.Style.STROKE);
        alignedRingPaint.setStrokeWidth(10f);
        alignedRingPaint.setColor(Color.parseColor("#00FF87"));

        alignedGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        alignedGlowPaint.setStyle(Paint.Style.STROKE);
        alignedGlowPaint.setStrokeWidth(28f);
        alignedGlowPaint.setColor(Color.parseColor("#6600FF87"));

        innerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        innerBgPaint.setStyle(Paint.Style.FILL);
        innerBgPaint.setColor(Color.parseColor("#1C151D26"));

        majorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        majorTickPaint.setStyle(Paint.Style.STROKE);
        majorTickPaint.setStrokeWidth(4f);
        majorTickPaint.setColor(Color.parseColor("#CCFFFFFF"));

        minorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        minorTickPaint.setStyle(Paint.Style.STROKE);
        minorTickPaint.setStrokeWidth(2f);
        minorTickPaint.setColor(Color.parseColor("#44FFFFFF"));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);

        northTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        northTextPaint.setColor(Color.parseColor("#00FF87"));
        northTextPaint.setFakeBoldText(true);
        northTextPaint.setTextAlign(Paint.Align.CENTER);

        qiblaMarkerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qiblaMarkerPaint.setStyle(Paint.Style.FILL);
        qiblaMarkerPaint.setColor(Color.parseColor("#00FF87"));

        qiblaTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qiblaTextPaint.setColor(Color.parseColor("#0B0F12"));
        qiblaTextPaint.setFakeBoldText(true);
        qiblaTextPaint.setTextAlign(Paint.Align.CENTER);

        pointerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pointerPaint.setStyle(Paint.Style.FILL);
        pointerPaint.setColor(Color.parseColor("#00FF87"));

        centerTextLargePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerTextLargePaint.setColor(Color.WHITE);
        centerTextLargePaint.setFakeBoldText(true);
        centerTextLargePaint.setTextAlign(Paint.Align.CENTER);

        centerTextSmallPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerTextSmallPaint.setColor(Color.parseColor("#9EA6B8"));
        centerTextSmallPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setHeading(float newHeading) {
        setHeading(newHeading, true);
    }

    public void setHeading(float newHeading, boolean animate) {
        float delta = (newHeading - this.headingDegrees + 540.0f) % 360.0f - 180.0f;
        float target = this.headingDegrees + delta;

        if (!animate) {
            this.headingDegrees = (target + 360.0f) % 360.0f;
            invalidate();
            return;
        }

        if (headingAnimator != null && headingAnimator.isRunning()) {
            headingAnimator.cancel();
        }

        headingAnimator = ValueAnimator.ofFloat(this.headingDegrees, target);
        headingAnimator.setDuration(120);
        headingAnimator.setInterpolator(new LinearInterpolator());
        headingAnimator.addUpdateListener(animation -> {
            float val = (float) animation.getAnimatedValue();
            this.headingDegrees = (val + 360.0f) % 360.0f;
            invalidate();
        });
        headingAnimator.start();
    }

    public void setQiblaAzimuth(float qiblaAzimuth) {
        this.qiblaAzimuth = (qiblaAzimuth + 360.0f) % 360.0f;
        invalidate();
    }

    public void setSimulationMode(boolean simulationMode) {
        this.isSimulationMode = simulationMode;
        invalidate();
    }

    public float getHeadingDegrees() {
        return headingDegrees;
    }

    public float getQiblaAzimuth() {
        return qiblaAzimuth;
    }

    public boolean isAligned() {
        float angleDiff = QiblaCalculator.calculateAngleDifference(headingDegrees, qiblaAzimuth);
        return QiblaCalculator.isAligned(angleDiff, toleranceDegrees);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) * 0.82f;

        if (radius <= 0) return;

        boolean aligned = isAligned();

        // 1. Draw outer glowing ring
        if (aligned) {
            canvas.drawCircle(cx, cy, radius + 8, alignedGlowPaint);
            canvas.drawCircle(cx, cy, radius, alignedRingPaint);
        } else {
            canvas.drawCircle(cx, cy, radius + 4, outerGlowPaint);
            canvas.drawCircle(cx, cy, radius, outerRingPaint);
        }

        // 2. Draw dark glass inner disk
        canvas.drawCircle(cx, cy, radius * 0.88f, innerBgPaint);

        // 3. Draw static Top Pointer (represents front/top of user device at 12 o'clock)
        drawTopDevicePointer(canvas, cx, cy, radius, aligned);

        // 4. Rotate Canvas by -headingDegrees for compass dial
        canvas.save();
        canvas.rotate(-headingDegrees, cx, cy);

        // 5. Draw Ticks & Direction Labels
        textPaint.setTextSize(radius * 0.10f);
        northTextPaint.setTextSize(radius * 0.12f);

        for (int i = 0; i < 360; i += 5) {
            float angleRad = (float) Math.toRadians(i);
            float startR = radius * 0.88f;

            if (i % 30 == 0) {
                float endR = radius * 0.77f;
                float startX = cx + startR * (float) Math.sin(angleRad);
                float startY = cy - startR * (float) Math.cos(angleRad);
                float endX = cx + endR * (float) Math.sin(angleRad);
                float endY = cy - endR * (float) Math.cos(angleRad);
                canvas.drawLine(startX, startY, endX, endY, majorTickPaint);

                // Cardinal & Intercardinal labels
                float textR = radius * 0.65f;
                float textX = cx + textR * (float) Math.sin(angleRad);
                float textY = cy - textR * (float) Math.cos(angleRad);

                String label = getDegreeLabel(i);
                Paint p = (i == 0) ? northTextPaint : textPaint;

                canvas.save();
                canvas.rotate(i, textX, textY);
                canvas.drawText(label, textX, textY + (p.getTextSize() / 3f), p);
                canvas.restore();

            } else if (i % 10 == 0) {
                float endR = radius * 0.82f;
                float startX = cx + startR * (float) Math.sin(angleRad);
                float startY = cy - startR * (float) Math.cos(angleRad);
                float endX = cx + endR * (float) Math.sin(angleRad);
                float endY = cy - endR * (float) Math.cos(angleRad);
                canvas.drawLine(startX, startY, endX, endY, minorTickPaint);
            }
        }

        // 6. Draw Qibla Direction Marker on Dial
        drawQiblaMarker(canvas, cx, cy, radius * 0.88f, qiblaAzimuth);

        // 7. Draw Compass Center Rose
        drawCompassRose(canvas, cx, cy, radius * 0.28f);

        canvas.restore(); // Restore dial rotation

        // 8. Draw Center Degree Readout
        drawCenterReadout(canvas, cx, cy, radius, aligned);
    }

    private void drawTopDevicePointer(Canvas canvas, float cx, float cy, float radius, boolean aligned) {
        Path pointerPath = new Path();
        float topY = cy - radius - 18f;
        pointerPath.moveTo(cx, topY);
        pointerPath.lineTo(cx - 14f, topY - 24f);
        pointerPath.lineTo(cx + 14f, topY - 24f);
        pointerPath.close();

        pointerPaint.setColor(aligned ? Color.parseColor("#00FF87") : Color.parseColor("#FFD600"));
        canvas.drawPath(pointerPath, pointerPaint);
    }

    private void drawQiblaMarker(Canvas canvas, float cx, float cy, float markerRadius, float qiblaAngle) {
        canvas.save();
        canvas.rotate(qiblaAngle, cx, cy);

        float markerY = cy - markerRadius;

        // Glowing Kaaba Badge on Dial
        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setStyle(Paint.Style.FILL);
        glowPaint.setColor(Color.parseColor("#6600FF87"));
        canvas.drawCircle(cx, markerY, 22f, glowPaint);

        canvas.drawCircle(cx, markerY, 16f, qiblaMarkerPaint);

        // Kaaba Symbol inside Marker
        qiblaTextPaint.setTextSize(14f);
        canvas.drawText("K", cx, markerY + 5f, qiblaTextPaint);

        // Arrow indicator pointing out to Qibla
        Path arrow = new Path();
        arrow.moveTo(cx, markerY - 22f);
        arrow.lineTo(cx - 10f, markerY - 8f);
        arrow.lineTo(cx + 10f, markerY - 8f);
        arrow.close();
        canvas.drawPath(arrow, qiblaMarkerPaint);

        canvas.restore();
    }

    private void drawCompassRose(Canvas canvas, float cx, float cy, float roseRadius) {
        Paint northNeedle = new Paint(Paint.ANTI_ALIAS_FLAG);
        northNeedle.setStyle(Paint.Style.FILL);
        northNeedle.setColor(Color.parseColor("#00FF87"));

        Paint southNeedle = new Paint(Paint.ANTI_ALIAS_FLAG);
        southNeedle.setStyle(Paint.Style.FILL);
        southNeedle.setColor(Color.parseColor("#44FFFFFF"));

        // North pointer
        Path np = new Path();
        np.moveTo(cx, cy - roseRadius);
        np.lineTo(cx - 8f, cy);
        np.lineTo(cx, cy - 4f);
        np.close();
        canvas.drawPath(np, northNeedle);

        // South pointer
        Path sp = new Path();
        sp.moveTo(cx, cy + roseRadius);
        sp.lineTo(cx + 8f, cy);
        sp.lineTo(cx, cy + 4f);
        sp.close();
        canvas.drawPath(sp, southNeedle);

        // Center pivot circle
        Paint pivot = new Paint(Paint.ANTI_ALIAS_FLAG);
        pivot.setColor(Color.parseColor("#0B0F12"));
        canvas.drawCircle(cx, cy, 10f, pivot);

        pivot.setColor(Color.parseColor("#00FF87"));
        canvas.drawCircle(cx, cy, 5f, pivot);
    }

    private void drawCenterReadout(Canvas canvas, float cx, float cy, float radius, boolean aligned) {
        // Draw central readout badge background
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.parseColor("#CC0B0F12"));
        canvas.drawCircle(cx, cy, radius * 0.32f, bgPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        borderPaint.setColor(aligned ? Color.parseColor("#00FF87") : Color.parseColor("#33FFFFFF"));
        canvas.drawCircle(cx, cy, radius * 0.32f, borderPaint);

        centerTextLargePaint.setTextSize(radius * 0.16f);
        centerTextSmallPaint.setTextSize(radius * 0.08f);

        String headingText = String.format(Locale.getDefault(), "%.0f°", headingDegrees);
        canvas.drawText(headingText, cx, cy - 4f, centerTextLargePaint);

        String subText = aligned ? "TEPAT" : (isSimulationMode ? "SIMULASI" : "ORIENTASI");
        if (aligned) {
            centerTextSmallPaint.setColor(Color.parseColor("#00FF87"));
        } else if (isSimulationMode) {
            centerTextSmallPaint.setColor(Color.parseColor("#FFD600"));
        } else {
            centerTextSmallPaint.setColor(Color.parseColor("#9EA6B8"));
        }
        canvas.drawText(subText, cx, cy + (radius * 0.12f), centerTextSmallPaint);
    }

    private String getDegreeLabel(int degree) {
        switch (degree) {
            case 0:
                return "N";
            case 45:
                return "NE";
            case 90:
                return "E";
            case 135:
                return "SE";
            case 180:
                return "S";
            case 225:
                return "SW";
            case 270:
                return "W";
            case 315:
                return "NW";
            default:
                return String.valueOf(degree);
        }
    }
}
