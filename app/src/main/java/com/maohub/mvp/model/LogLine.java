package com.maohub.mvp.model;

import java.util.ArrayList;

public class LogLine {

    private final int number;
    private final String text;
    private final boolean group;
    private boolean collapsed;
    private final ArrayList<LogLine> children = new ArrayList<>();

    public LogLine(int number, String text, boolean group) {
        this.number = number;
        this.text = text;
        this.group = group;
    }

    public int getNumber() { return number; }
    public String getText() { return text; }
    public boolean isGroup() { return group; }
    public boolean isCollapsed() { return collapsed; }
    public void setCollapsed(boolean collapsed) { this.collapsed = collapsed; }
    public ArrayList<LogLine> getChildren() { return children; }
}
