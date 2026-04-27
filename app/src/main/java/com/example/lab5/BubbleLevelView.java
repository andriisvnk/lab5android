package com.example.lab5;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.hardware.SensorManager;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Locale;

public class BubbleLevelView extends View {

    private static final float MAX_VISIBLE_ANGLE = 30f;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final Path clipPath = new Path();

    private float pitch = 0f;
    private float roll = 0f;
    private float totalAngle = 0f;
    private int levelColor = Color.parseColor("#1B5E20");
    private int accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH;

    public BubbleLevelView(Context context) {
        super(context);
        init();
    }

    public BubbleLevelView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BubbleLevelView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public void setLevel(float pitch, float roll, float totalAngle, int levelColor) {
        this.pitch = pitch;
        this.roll = roll;
        this.totalAngle = totalAngle;
        this.levelColor = levelColor;
        invalidate();
    }

    public void setAccuracy(int accuracy) {
        this.accuracy = accuracy;
        invalidate();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        fillPaint.setStyle(Paint.Style.FILL);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setColor(Color.parseColor("#263247"));
        textPaint.setTextAlign(Paint.Align.CENTER);
        bubblePaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        float centerX = width / 2f;
        float centerY = height / 2f;
        float padding = dp(18);
        float radius = Math.min(width, height) / 2f - padding;

        bounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);

        drawBase(canvas, centerX, centerY, radius);
        drawHorizon(canvas, centerX, centerY, radius);
        drawBubble(canvas, centerX, centerY, radius);
        drawLabels(canvas, centerX, centerY, radius);
    }

    private void drawBase(Canvas canvas, float centerX, float centerY, float radius) {
        fillPaint.setColor(Color.WHITE);
        fillPaint.setShadowLayer(dp(10), 0f, dp(4), Color.argb(35, 0, 0, 0));
        canvas.drawCircle(centerX, centerY, radius, fillPaint);
        fillPaint.clearShadowLayer();

        linePaint.setStrokeWidth(dp(2));
        linePaint.setColor(Color.parseColor("#CFD6E4"));
        canvas.drawCircle(centerX, centerY, radius, linePaint);
        canvas.drawCircle(centerX, centerY, radius * 0.62f, linePaint);
        canvas.drawCircle(centerX, centerY, radius * 0.28f, linePaint);

        linePaint.setStrokeWidth(dp(1.5f));
        canvas.drawLine(centerX - radius, centerY, centerX + radius, centerY, linePaint);
        canvas.drawLine(centerX, centerY - radius, centerX, centerY + radius, linePaint);
    }

    private void drawHorizon(Canvas canvas, float centerX, float centerY, float radius) {
        float offset = clamp(pitch / MAX_VISIBLE_ANGLE, -1f, 1f) * radius * 0.62f;

        canvas.save();
        clipPath.reset();
        clipPath.addOval(bounds, Path.Direction.CW);
        canvas.clipPath(clipPath);
        canvas.rotate(-roll, centerX, centerY);

        fillPaint.setColor(Color.parseColor("#DDEBFF"));
        canvas.drawRect(centerX - radius, centerY - radius, centerX + radius, centerY + offset, fillPaint);

        fillPaint.setColor(Color.parseColor("#F8D7B5"));
        canvas.drawRect(centerX - radius, centerY + offset, centerX + radius, centerY + radius, fillPaint);

        linePaint.setStrokeWidth(dp(4));
        linePaint.setColor(levelColor);
        canvas.drawLine(centerX - radius, centerY + offset, centerX + radius, centerY + offset, linePaint);
        canvas.restore();
    }

    private void drawBubble(Canvas canvas, float centerX, float centerY, float radius) {
        float bubbleX = centerX + clamp(roll / MAX_VISIBLE_ANGLE, -1f, 1f) * radius * 0.56f;
        float bubbleY = centerY + clamp(pitch / MAX_VISIBLE_ANGLE, -1f, 1f) * radius * 0.56f;
        float bubbleRadius = radius * 0.13f;

        bubblePaint.setColor(Color.argb(45, Color.red(levelColor), Color.green(levelColor), Color.blue(levelColor)));
        canvas.drawCircle(bubbleX, bubbleY, bubbleRadius * 1.55f, bubblePaint);

        bubblePaint.setColor(levelColor);
        canvas.drawCircle(bubbleX, bubbleY, bubbleRadius, bubblePaint);

        fillPaint.setColor(Color.WHITE);
        canvas.drawCircle(bubbleX - bubbleRadius * 0.32f, bubbleY - bubbleRadius * 0.32f, bubbleRadius * 0.28f, fillPaint);
    }

    private void drawLabels(Canvas canvas, float centerX, float centerY, float radius) {
        textPaint.setTextSize(dp(15));
        textPaint.setFakeBoldText(true);
        canvas.drawText("0°", centerX, centerY + radius * 0.05f, textPaint);
        canvas.drawText(String.format(Locale.US, "%.1f°", totalAngle), centerX, centerY + radius + dp(26), textPaint);

        textPaint.setTextSize(dp(12));
        textPaint.setFakeBoldText(false);
        canvas.drawText("Точність датчика: " + getAccuracyText(), centerX, centerY - radius - dp(12), textPaint);
    }

    private String getAccuracyText() {
        if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH) {
            return "висока";
        }
        if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) {
            return "середня";
        }
        if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            return "низька";
        }
        return "калібрування";
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
