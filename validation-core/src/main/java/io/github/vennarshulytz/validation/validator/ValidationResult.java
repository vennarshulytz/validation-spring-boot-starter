package io.github.vennarshulytz.validation.validator;

import io.github.vennarshulytz.validation.exception.ValidationException;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 校验结果
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
public class ValidationResult {

    private final List<FieldError> errors = new ArrayList<>();
    private final boolean failFast;
    private volatile boolean shouldStop = false;

    public ValidationResult(boolean failFast) {
        this.failFast = failFast;
    }

    public void addError(String field, String message, Object rejectedValue) {
        addError(field, message, rejectedValue, null);
    }

    public void addError(String field, String message, Object rejectedValue, String code) {
        errors.add(new FieldError(field, message, rejectedValue, code));
        if (failFast) {
            shouldStop = true;
        }
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public boolean shouldStop() {
        return shouldStop;
    }

    public List<FieldError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public Map<String, List<FieldError>> getErrorsByField() {
        Map<String, List<FieldError>> grouped = new LinkedHashMap<>();
        for (FieldError error : errors) {
            grouped.computeIfAbsent(error.getField(), key -> new ArrayList<>()).add(error);
        }

        Map<String, List<FieldError>> result = new LinkedHashMap<>(grouped.size());
        for (Map.Entry<String, List<FieldError>> entry : grouped.entrySet()) {
            result.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        }
        return Collections.unmodifiableMap(result);
    }

    public Map<String, List<String>> getMessagesByField() {
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (FieldError error : errors) {
            grouped.computeIfAbsent(error.getField(), key -> new ArrayList<>()).add(error.getMessage());
        }

        Map<String, List<String>> result = new LinkedHashMap<>(grouped.size());
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            result.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        }
        return Collections.unmodifiableMap(result);
    }

    public List<Map<String, Object>> toFieldErrorMaps() {
        List<Map<String, Object>> result = new ArrayList<>(errors.size());
        for (FieldError error : errors) {
            result.add(error.toMap());
        }
        return Collections.unmodifiableList(result);
    }

    public Map<String, Object> toResponseBody() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("valid", !hasErrors());
        body.put("message", getErrorMessage());
        body.put("errors", toFieldErrorMaps());
        body.put("fieldErrors", getMessagesByField());
        return Collections.unmodifiableMap(body);
    }

    public String getErrorMessage() {
        return getErrorMessage("; ");
    }

    public String getErrorMessage(CharSequence delimiter) {
        if (errors.isEmpty()) {
            return "";
        }
        StringJoiner joiner = new StringJoiner(delimiter);
        for (FieldError error : errors) {
            joiner.add(error.getField() + ": " + error.getMessage());
        }
        return joiner.toString();
    }

    public void throwIfInvalid() {
        if (hasErrors()) {
            throw new ValidationException(this);
        }
    }

    public <X extends Throwable> void throwIfInvalid(java.util.function.Function<ValidationResult, X> exceptionSupplier) throws X {
        if (hasErrors()) {
            throw exceptionSupplier.apply(this);
        }
    }

    /**
     * 字段错误
     */
    public static class FieldError {
        private final String field;
        private final String message;
        private final Object rejectedValue;
        private final String code;

        public FieldError(String field, String message, Object rejectedValue) {
            this(field, message, rejectedValue, null);
        }

        public FieldError(String field, String message, Object rejectedValue, String code) {
            this.field = field;
            this.message = message;
            this.rejectedValue = rejectedValue;
            this.code = code;
        }

        public String getField() {
            return field;
        }

        public String getMessage() {
            return message;
        }

        public Object getRejectedValue() {
            return rejectedValue;
        }

        public String getCode() {
            return code;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("field", field);
            result.put("message", message);
            result.put("rejectedValue", rejectedValue);
            if (code != null && !code.isEmpty()) {
                result.put("code", code);
            }
            return Collections.unmodifiableMap(result);
        }

        public Map.Entry<String, String> toMessageEntry() {
            return new AbstractMap.SimpleImmutableEntry<>(field, message);
        }

        @Override
        public String toString() {
            return "FieldError{field='" + field + "', message='" + message + "', code='" + code + "'}";
        }
    }
}
