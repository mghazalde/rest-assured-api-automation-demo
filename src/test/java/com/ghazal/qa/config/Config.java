package com.ghazal.qa.config;

/** Central configuration. Override the target API with -Dbase.uri=... */
public final class Config {
    public static final String BASE_URI = System.getProperty("base.uri", "http://127.0.0.1:3210");

    private Config() {
    }
}
