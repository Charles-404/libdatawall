package com.library.bigscreen.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Screen screen = new Screen();
    private final Collector collector = new Collector();

    public Screen getScreen() {
        return screen;
    }

    public Collector getCollector() {
        return collector;
    }

    public static class Screen {
        private String cacheKey = "screen:home:all";
        private long cacheTtlSeconds = 300;

        public String getCacheKey() {
            return cacheKey;
        }

        public void setCacheKey(String cacheKey) {
            this.cacheKey = cacheKey;
        }

        public long getCacheTtlSeconds() {
            return cacheTtlSeconds;
        }

        public void setCacheTtlSeconds(long cacheTtlSeconds) {
            this.cacheTtlSeconds = cacheTtlSeconds;
        }
    }

    public static class Collector {
        private boolean useMockData = false;
        private String timezone = "Asia/Shanghai";

        public boolean isUseMockData() {
            return useMockData;
        }

        public void setUseMockData(boolean useMockData) {
            this.useMockData = useMockData;
        }

        public String getTimezone() {
            return timezone;
        }

        public void setTimezone(String timezone) {
            this.timezone = timezone;
        }
    }
}
