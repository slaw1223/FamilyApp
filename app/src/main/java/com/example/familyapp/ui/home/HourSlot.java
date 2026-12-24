package com.example.familyapp.ui.home;

import java.util.ArrayList;
import java.util.List;

public class HourSlot {

    private final int hour;
    private final String label;
    private final List<String> events;

    public HourSlot(int hour, String label) {
        this.hour = hour;
        this.label = label;
        this.events = new ArrayList<>();
    }

    public int getHour() {
        return hour;
    }

    public String getLabel() {
        return label;
    }

    public List<String> getEvents() {
        return events;
    }
}
