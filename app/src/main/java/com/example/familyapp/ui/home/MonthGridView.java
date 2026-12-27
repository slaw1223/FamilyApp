package com.example.familyapp.ui.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.example.familyapp.data.Event;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MonthGridView extends View {

    public interface OnDateSelectedListener {
        void onDateSelected(int year, int month, int dayOfMonth);
        void onMonthChanged(Date monthStart, Date monthEnd);
    }

    private static final String[] WEEKDAYS = {"Pn", "Wt", "Śr", "Cz", "Pt", "Sb", "Nd"};
    private static final int[] GROUP_PALETTE = {
            0xFF2E7D32, // zieleń
            0xFF1565C0, // niebieski
            0xFFEF6C00, // pomarańcz
            0xFF6A1B9A, // fiolet
            0xFFC62828, // czerwień
            0xFF00838F  // morski
    };

    private final float density;
    private final float headerHeightPx;
    private final float weekdayHeightPx;
    private final float cellHeightPx;

    private final Paint headerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint navArrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint weekdayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dayTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mutedDayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint todayRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF prevArrowRect = new RectF();
    private final RectF nextArrowRect = new RectF();
    private final List<DayCell> dayCells = new ArrayList<>(42);
    private final Map<String, Set<String>> groupsByDay = new HashMap<>();
    private final Map<String, Integer> groupColorMap = new HashMap<>();

    private final SimpleDateFormat dayKeyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat monthTitleFormat = new SimpleDateFormat("LLLL yyyy", new Locale("pl"));

    private final Calendar displayedMonth = Calendar.getInstance();
    private final Calendar selectedDate = Calendar.getInstance();
    private final Calendar todayDate = Calendar.getInstance();

    private OnDateSelectedListener listener;

    private static class DayCell {
        final int year;
        final int month; // 0-based
        final int day;
        final boolean inCurrentMonth;
        final RectF rect;
        final String key;

        DayCell(int year, int month, int day, boolean inCurrentMonth, RectF rect, String key) {
            this.year = year;
            this.month = month;
            this.day = day;
            this.inCurrentMonth = inCurrentMonth;
            this.rect = rect;
            this.key = key;
        }
    }

    public MonthGridView(Context context) {
        this(context, null);
    }

    public MonthGridView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        headerHeightPx = 48f * density;
        weekdayHeightPx = 28f * density;
        cellHeightPx = 52f * density;

        displayedMonth.setFirstDayOfWeek(Calendar.MONDAY);
        selectedDate.setFirstDayOfWeek(Calendar.MONDAY);
        todayDate.setFirstDayOfWeek(Calendar.MONDAY);

        normalizeToMonthStart(displayedMonth);

        headerTextPaint.setColor(Color.WHITE);
        headerTextPaint.setTextSize(16f * density);
        headerTextPaint.setFakeBoldText(true);
        headerTextPaint.setTextAlign(Paint.Align.CENTER);

        navArrowPaint.setColor(0xFFE0E0E0);
        navArrowPaint.setTextSize(20f * density);
        navArrowPaint.setFakeBoldText(true);
        navArrowPaint.setTextAlign(Paint.Align.CENTER);

        weekdayPaint.setColor(0xFF9E9E9E);
        weekdayPaint.setTextSize(12f * density);
        weekdayPaint.setTextAlign(Paint.Align.CENTER);

        dayTextPaint.setColor(Color.WHITE);
        dayTextPaint.setTextSize(14f * density);
        dayTextPaint.setTextAlign(Paint.Align.CENTER);

        mutedDayPaint.setColor(0x66FFFFFF);
        mutedDayPaint.setTextSize(14f * density);
        mutedDayPaint.setTextAlign(Paint.Align.CENTER);

        selectedCirclePaint.setColor(0xFF00BFA5);
        selectedCirclePaint.setStyle(Paint.Style.FILL);

        todayRingPaint.setColor(0xFF00BFA5);
        todayRingPaint.setStyle(Paint.Style.STROKE);
        todayRingPaint.setStrokeWidth(1.5f * density);

        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.listener = listener;
    }

    public void setEventsForMonth(List<Event> events) {
        groupsByDay.clear();
        if (events != null) {
            Calendar iter = Calendar.getInstance();
            Calendar endCal = Calendar.getInstance();

            for (Event event : events) {
                if (event == null || event.getStartingDate() == null) {
                    continue;
                }
                String groupId = event.getGroupId() != null ? event.getGroupId() : "default";

                iter.setTime(event.getStartingDate());
                zeroTime(iter);

                Date endDate = event.getEndingDate() != null ? event.getEndingDate() : event.getStartingDate();
                endCal.setTime(endDate);
                zeroTime(endCal);

                while (!iter.after(endCal)) {
                    String key = dayKeyFormat.format(iter.getTime());
                    groupsByDay.computeIfAbsent(key, k -> new HashSet<>()).add(groupId);
                    iter.add(Calendar.DAY_OF_MONTH, 1);
                }
            }
        }
        invalidate();
    }

    public void setSelectedDate(int year, int month, int dayOfMonth) {
        selectedDate.set(Calendar.YEAR, year);
        selectedDate.set(Calendar.MONTH, month);
        selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);

        displayedMonth.set(Calendar.YEAR, year);
        displayedMonth.set(Calendar.MONTH, month);
        normalizeToMonthStart(displayedMonth);

        invalidate();
        notifyMonthRange();
    }

    public void notifyInitialMonthRange() {
        notifyMonthRange();
    }

    private void notifyMonthRange() {
        if (listener == null) {
            return;
        }
        Calendar start = (Calendar) displayedMonth.clone();
        normalizeToMonthStart(start);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);

        listener.onMonthChanged(start.getTime(), end.getTime());
    }

    private void shiftMonth(int delta) {
        displayedMonth.add(Calendar.MONTH, delta);
        normalizeToMonthStart(displayedMonth);
        invalidate();
        notifyMonthRange();
    }

    private int colorForGroup(String groupId) {
        Integer existing = groupColorMap.get(groupId);
        if (existing != null) {
            return existing;
        }
        int color = GROUP_PALETTE[Math.abs(groupId.hashCode()) % GROUP_PALETTE.length];
        groupColorMap.put(groupId, color);
        return color;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(headerHeightPx + weekdayHeightPx + (6f * cellHeightPx));
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        dayCells.clear();

        float width = getWidth();
        float colWidth = width / 7f;

        // 1. Nagłówek miesiąca + strzałki
        prevArrowRect.set(0f, 0f, colWidth * 1.2f, headerHeightPx);
        nextArrowRect.set(width - colWidth * 1.2f, 0f, width, headerHeightPx);

        canvas.drawText("<", prevArrowRect.centerX(), headerHeightPx * 0.65f, navArrowPaint);
        canvas.drawText(">", nextArrowRect.centerX(), headerHeightPx * 0.65f, navArrowPaint);

        String title = monthTitleFormat.format(displayedMonth.getTime());
        if (!title.isEmpty()) {
            title = Character.toUpperCase(title.charAt(0)) + title.substring(1);
        }
        canvas.drawText(title, width / 2f, headerHeightPx * 0.65f, headerTextPaint);

        // 2. Dni tygodnia (Pn..Nd)
        float weekdayY = headerHeightPx + weekdayHeightPx * 0.68f;
        for (int i = 0; i < 7; i++) {
            float cx = i * colWidth + colWidth / 2f;
            canvas.drawText(WEEKDAYS[i], cx, weekdayY, weekdayPaint);
        }

        // 3. Siatka 6x7
        Calendar cursor = (Calendar) displayedMonth.clone();
        cursor.setFirstDayOfWeek(Calendar.MONDAY);
        int firstDayOfWeek = cursor.get(Calendar.DAY_OF_WEEK);
        int offsetFromMonday = (firstDayOfWeek - Calendar.MONDAY + 7) % 7;
        cursor.add(Calendar.DAY_OF_MONTH, -offsetFromMonday);

        int targetYear = displayedMonth.get(Calendar.YEAR);
        int targetMonth = displayedMonth.get(Calendar.MONTH);

        float gridTop = headerHeightPx + weekdayHeightPx;

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 7; col++) {
                float left = col * colWidth;
                float top = gridTop + row * cellHeightPx;
                RectF cellRect = new RectF(left, top, left + colWidth, top + cellHeightPx);

                int y = cursor.get(Calendar.YEAR);
                int m = cursor.get(Calendar.MONTH);
                int d = cursor.get(Calendar.DAY_OF_MONTH);
                boolean inCurrentMonth = (y == targetYear && m == targetMonth);
                String key = dayKeyFormat.format(cursor.getTime());

                dayCells.add(new DayCell(y, m, d, inCurrentMonth, cellRect, key));

                float cx = cellRect.centerX();
                float cy = cellRect.top + cellHeightPx * 0.44f;
                float radius = Math.min(colWidth, cellHeightPx) * 0.34f;

                boolean isSelected = isSameDay(cursor, selectedDate);
                boolean isToday = isSameDay(cursor, todayDate);

                if (isSelected) {
                    canvas.drawCircle(cx, cy, radius, selectedCirclePaint);
                } else if (isToday) {
                    canvas.drawCircle(cx, cy, radius, todayRingPaint);
                }

                Paint textPaint = inCurrentMonth ? dayTextPaint : mutedDayPaint;
                float textY = cy + (textPaint.getTextSize() * 0.35f);
                canvas.drawText(String.valueOf(d), cx, textY, textPaint);

                // Kropki wydarzeń (max 3 kolory na dzień)
                Set<String> dayGroups = groupsByDay.get(key);
                if (dayGroups != null && !dayGroups.isEmpty()) {
                    List<String> groupList = new ArrayList<>(dayGroups);
                    int dotCount = Math.min(3, groupList.size());
                    float dotRadius = 3f * density;
                    float dotSpacing = 8f * density;
                    float totalSpan = (dotCount - 1) * dotSpacing;
                    float startDotX = cx - totalSpan / 2f;
                    float dotY = cellRect.bottom - 8f * density;

                    for (int i = 0; i < dotCount; i++) {
                        dotPaint.setColor(colorForGroup(groupList.get(i)));
                        canvas.drawCircle(startDotX + i * dotSpacing, dotY, dotRadius, dotPaint);
                    }
                }

                cursor.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();

            if (prevArrowRect.contains(x, y)) {
                shiftMonth(-1);
                return true;
            }
            if (nextArrowRect.contains(x, y)) {
                shiftMonth(1);
                return true;
            }

            for (DayCell cell : dayCells) {
                if (cell.rect.contains(x, y)) {
                    setSelectedDate(cell.year, cell.month, cell.day);
                    if (listener != null) {
                        listener.onDateSelected(cell.year, cell.month, cell.day);
                    }
                    return true;
                }
            }
        }
        return true;
    }

    private static void normalizeToMonthStart(Calendar cal) {
        cal.set(Calendar.DAY_OF_MONTH, 1);
        zeroTime(cal);
    }

    private static void zeroTime(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private static boolean isSameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
