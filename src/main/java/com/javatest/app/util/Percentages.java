package com.javatest.app.util;

/** Small shared helpers for correct/total → percentage, used by stats + results. */
public final class Percentages {

    private Percentages() {}

    /** correct/total as a 0–100 percentage; 0 when total is 0 (no division by zero). */
    public static double percent(long correct, long total) {
        return total == 0 ? 0.0 : (correct * 100.0) / total;
    }
}
