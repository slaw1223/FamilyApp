package com.example.familyapp.ui.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.example.familyapp.data.Event;

import org.w3c.dom.Text;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DayTimelineView extends View {

    public interface OnTimelineClickListener {
        void onEventClick(Event event);
        void onEmptyHourClick(int hour);
    }

    private static final int[] GROUP_PALETTE = {
            0xFF2E7D32, // zieleń
            0xFF1565C0, // niebieski
            0xFFEF6C00, // pomarańcz
            0xFF6A1B9A, // fiolet
            0xFFC62828, // czerwień
            0xFF00838F  // morski
    };

    private final float hourHeightPx;
    private final float labelWidthPx;
    private final float density;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eventFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint eventTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eventSubTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<Event> events = new ArrayList<>();
    private final List<EventBlock> drawnBlocks = new ArrayList<>();
    private final Map<String, Integer> groupColorMap = new HashMap<>();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

    private Date selectedDayStart;
    private Date selectedDayEnd;
    private OnTimelineClickListener clickListener;

    private static class EventBlock {
        final Event event;
        final RectF rect;

        EventBlock(Event event, RectF rect) {
            this.event = event;
            this.rect = rect;
        }
    }

    public DayTimelineView(Context context) {
        this(context, null);
    }

    public DayTimelineView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        hourHeightPx = 64f * density;
        labelWidthPx = 56f * density;

        gridPaint.setColor(0x33888888);
        gridPaint.setStrokeWidth(1f * density);

        labelPaint.setColor(0xFF9E9E9E);
        labelPaint.setTextSize(12f * density);

        eventFillPaint.setStyle(Paint.Style.FILL);

        eventTextPaint.setColor(Color.WHITE);
        eventTextPaint.setTextSize(13f * density);
        eventTextPaint.setFakeBoldText(true);

        eventSubTextPaint.setColor(0xE6FFFFFF);
        eventSubTextPaint.setTextSize(11f * density);
    }

    public void setOnTimelineClickListener(OnTimelineClickListener listener) {
        this.clickListener = listener;
    }

    public void setDayRange(Date dayStart, Date dayEnd) {
        this.selectedDayStart = dayStart;
        this.selectedDayEnd = dayEnd;
        invalidate();
    }

    public void setEvents(List<Event> newEvents) {
        events.clear();
        if (newEvents != null) {
            events.addAll(newEvents);
        }
        invalidate();
    }

    public int getHourOffsetPx(int hour) {
        int clamped = Math.max(0, Math.min(23, hour));
        return Math.round(clamped * hourHeightPx);
    }

    private int colorForGroup(String groupId) {
        if (groupId == null) {
            return GROUP_PALETTE[0];
        }
        Integer existing = groupColorMap.get(groupId);
        if (existing != null) {
            return existing;
        }
        int color = GROUP_PALETTE[Math.abs(groupId.hashCode()) % GROUP_PALETTE.length];
        groupColorMap.put(groupId, color);
        return color;
    }

    private int colorForEvent(Event event) {
        int baseColor = colorForGroup(event.getGroupId());
        if (event == null) {
            return baseColor;
        }

        String key = event.getUid();
        if (key == null || key.trim().isEmpty()) {
            key = (event.getName() != null ? event.getName() : "")
                    + "|"
                    + (event.getStartingDate() != null ? event.getStartingDate().getTime() : 0L);
        }

        int bucket = Math.floorMod(key.hashCode(), 29) - 14; // -14..+14
        float lightnessDelta = bucket * 0.01f;

        float[] hsl = new float[3];
        ColorUtils.colorToHSL(baseColor, hsl);

        hsl[2] = Math.max(0.18f, Math.min(0.62f, hsl[2] + lightnessDelta));
        return ColorUtils.HSLToColor(hsl);
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(24f * hourHeightPx);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawnBlocks.clear();

        float width = getWidth();
        float contentLeft = labelWidthPx + 8f * density;
        float contentRight = width - 8f * density;

        // Siatka godzin 00:00 - 23:00
        for (int hour = 0; hour < 24; hour++) {
            float y = hour * hourHeightPx;
            String label = String.format(Locale.getDefault(), "%02d:00", hour);
            canvas.drawText(label, 8f * density, y + 14f * density, labelPaint);
            canvas.drawLine(labelWidthPx, y, width, y, gridPaint);
        }

        if (selectedDayStart == null || selectedDayEnd == null) {
            return;
        }

        long dayStartMs = selectedDayStart.getTime();
        long dayEndMs = selectedDayEnd.getTime();
        long dayDurationMs = dayEndMs - dayStartMs;
        if (dayDurationMs <= 0) {
            return;
        }

        // Prostokąty wydarzeń
        float radius = 8f * density;
        float pad = 2f * density;

        for (Event event : events) {
            if (event == null || event.getStartingDate() == null) {
                continue;
            }

            long startMs = event.getStartingDate().getTime();
            long endMs = event.getEndingDate() != null
                    ? event.getEndingDate().getTime()
                    : (startMs + 60L * 60L * 1000L);

            if (endMs <= dayStartMs || startMs >= dayEndMs) {
                continue;
            }

            long clampedStart = Math.max(startMs, dayStartMs);
            long clampedEnd = Math.min(endMs, dayEndMs);

            float startHours = (clampedStart - dayStartMs) / (60f * 60f * 1000f);
            float endHours = (clampedEnd - dayStartMs) / (60f * 60f * 1000f);

            float top = startHours * hourHeightPx + pad;
            float bottom = Math.max(top + 28f * density, endHours * hourHeightPx - pad);

            RectF rect = new RectF(contentLeft, top, contentRight, bottom);
            eventFillPaint.setColor(colorForEvent(event));
            canvas.drawRoundRect(rect, radius, radius, eventFillPaint);

            String title = event.getName() != null ? event.getName() : "Event";
            String timeRange = timeFmt.format(new Date(startMs)) + " - " + timeFmt.format(new Date(endMs));

            CharSequence clippedTitle = TextUtils.ellipsize(
                    title,
                    eventTextPaint,
                    Math.max(10f, rect.width() - 16f * density),
                    TextUtils.TruncateAt.END
            );

            canvas.drawText(clippedTitle.toString(), rect.left + 8f * density, rect.top + 18f * density, eventTextPaint);
            if (rect.height() >= 38f * density) {
                canvas.drawText(timeRange, rect.left + 8f * density, rect.top + 34f * density, eventSubTextPaint);
            }

            drawnBlocks.add(new EventBlock(event, rect));
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && clickListener != null) {
            float x = event.getX();
            float y = event.getY();

            for (int i = drawnBlocks.size() - 1; i >= 0; i--) {
                EventBlock block = drawnBlocks.get(i);
                if (block.rect.contains(x, y)) {
                    clickListener.onEventClick(block.event);
                    return true;
                }
            }

            int hour = Math.max(0, Math.min(23, (int) (y / hourHeightPx)));
            clickListener.onEmptyHourClick(hour);
            return true;
        }
        return true;
    }
}
