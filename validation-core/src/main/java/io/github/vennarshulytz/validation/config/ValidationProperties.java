package io.github.vennarshulytz.validation.config;


import io.github.vennarshulytz.validation.core.ValidationMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 校验配置属性
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
public class ValidationProperties {

    public static final long DEFAULT_CACHE_MAXIMUM_SIZE = 1024;
    public static final String DEFAULT_MESSAGE_BASENAME = "io/github/vennarshulytz/validation/ValidationMessages";

    private ValidationMode mode = ValidationMode.FAIL_FAST;
    private boolean enableI18n = false;
    private long cacheMaximumSize = DEFAULT_CACHE_MAXIMUM_SIZE;
    private List<String> messageBasenames = new ArrayList<>(Collections.singletonList(DEFAULT_MESSAGE_BASENAME));
    private boolean logEnabled = false;

    public ValidationProperties() {
    }

    public ValidationProperties(ValidationMode mode, boolean enableI18n, long cacheMaximumSize) {
        this(mode, enableI18n, cacheMaximumSize,
                Collections.singletonList(DEFAULT_MESSAGE_BASENAME), false);
    }

    public ValidationProperties(ValidationMode mode, boolean enableI18n, long cacheMaximumSize,
                                List<String> messageBasenames, boolean logEnabled) {
        this.mode = mode;
        this.enableI18n = enableI18n;
        setCacheMaximumSize(cacheMaximumSize);
        setMessageBasenames(messageBasenames);
        this.logEnabled = logEnabled;
    }

    public ValidationMode getMode() {
        return mode;
    }

    public void setMode(ValidationMode mode) {
        this.mode = mode;
    }

    public boolean isEnableI18n() {
        return enableI18n;
    }

    public void setEnableI18n(boolean enableI18n) {
        this.enableI18n = enableI18n;
    }

    public long getCacheMaximumSize() {
        return cacheMaximumSize;
    }

    public void setCacheMaximumSize(long cacheMaximumSize) {
        if (cacheMaximumSize <= 0) {
            throw new IllegalArgumentException(
                    "cacheMaximumSize must be positive, got: " + cacheMaximumSize);
        }
        this.cacheMaximumSize = cacheMaximumSize;
    }

    public List<String> getMessageBasenames() {
        return messageBasenames;
    }

    public void setMessageBasenames(List<String> messageBasenames) {
        if (messageBasenames == null || messageBasenames.isEmpty()) {
            this.messageBasenames = new ArrayList<>(Collections.singletonList(DEFAULT_MESSAGE_BASENAME));
            return;
        }

        List<String> sanitized = new ArrayList<>(messageBasenames.size());
        for (String basename : messageBasenames) {
            if (basename != null && !basename.trim().isEmpty()) {
                sanitized.add(basename.trim());
            }
        }
        if (sanitized.isEmpty()) {
            sanitized.add(DEFAULT_MESSAGE_BASENAME);
        }
        this.messageBasenames = sanitized;
    }

    public boolean isLogEnabled() {
        return logEnabled;
    }

    public void setLogEnabled(boolean logEnabled) {
        this.logEnabled = logEnabled;
    }
}
