package com.library.bigscreen.model.vo;

public record ChartPointVO(String name, long value, String author, String publisher) {
    public ChartPointVO(String name, long value) {
        this(name, value, null, null);
    }
}
