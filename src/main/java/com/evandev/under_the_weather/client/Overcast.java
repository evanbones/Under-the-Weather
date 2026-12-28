package com.evandev.under_the_weather.client;

public class Overcast {
    private static int depth;
    private static Thread thread;

    public static void enter() {
        if (depth++ == 0) thread = Thread.currentThread();
    }

    public static void exit() {
        depth--;
    }

    public static float scoped(float rain) {
        return depth > 0 && Thread.currentThread() == thread ? darken(rain) : rain;
    }

    public static float darken(float rain) {
        return Math.max(rain, CloudBlend.overcastRain());
    }
}
