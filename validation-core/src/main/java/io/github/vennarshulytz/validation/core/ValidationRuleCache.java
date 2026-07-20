package io.github.vennarshulytz.validation.core;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.vennarshulytz.validation.annotation.FieldConfig;
import io.github.vennarshulytz.validation.annotation.ValidateWith;
import io.github.vennarshulytz.validation.annotation.ValidationRule;
import io.github.vennarshulytz.validation.annotation.ValidationRules;
import io.github.vennarshulytz.validation.utils.PathMatchUtil;
import io.github.vennarshulytz.validation.utils.ValidationRulesUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;

/**
 * 校验规则缓存管理器
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
public class ValidationRuleCache {

    private final Cache<CacheKey, CachedRuleInfo> cache;

    public ValidationRuleCache(long maxSize) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(maxSize)
                .build();
    }

    /**
     * 获取缓存的规则信息
     */
    public CachedRuleInfo get(Method method, int parameterIndex, Parameter parameter) {
        CacheKey key = new CacheKey(method, parameterIndex);
        return cache.get(key, cacheKey -> {
            ValidationRules validationRules = ValidationEngine.findValidationRulesAnnotation(parameter);
            return parseRules(validationRules);
        });
    }

    /**
     * 解析并缓存规则（如果不存在）
     */
    public CachedRuleInfo parseRules(ValidationRules validationRules) {

        // ValidationRule[] value = validationRules.value();
        ValidationRule[] value = ValidationRulesUtils.resolve(validationRules);
        int length = value.length;
        if (length == 0) {
            return CachedRuleInfo.EMPTY;
        }
        List<CachedRule> rules = new ArrayList<>(length);
        Map<Class<?>, Set<String>> typeExplicitPaths = new HashMap<>();
        // 第一遍：收集每个类型的所有明确指定路径
        for (ValidationRule rule : value) {
            Class<?> type = rule.type();
            String path = rule.path();

            if (path != null && !path.isEmpty()) {
                typeExplicitPaths.computeIfAbsent(type, k -> new HashSet<>()).add(path);
            }

            rules.add(new CachedRule(rule, parseValidators(rule.validators())));
        }
        return new CachedRuleInfo(rules, typeExplicitPaths);
    }

    private List<CachedValidateWith> parseValidators(ValidateWith[] validators) {
        if (validators.length == 0) {
            return Collections.emptyList();
        }

        List<CachedValidateWith> result = new ArrayList<>(validators.length);
        for (ValidateWith validateWith : validators) {
            result.add(new CachedValidateWith(validateWith, parseParams(validateWith.params()),
                    parseFieldConfigs(validateWith.fields())));
        }
        return Collections.unmodifiableList(result);
    }

    private List<CachedFieldConfig> parseFieldConfigs(FieldConfig[] fieldConfigs) {
        if (fieldConfigs.length == 0) {
            return Collections.emptyList();
        }

        List<CachedFieldConfig> result = new ArrayList<>(fieldConfigs.length);
        for (FieldConfig fieldConfig : fieldConfigs) {
            String[] params = fieldConfig.params();
            result.add(new CachedFieldConfig(fieldConfig, parseParams(params), params.length > 0));
        }
        return Collections.unmodifiableList(result);
    }

    static Map<String, Object> parseParams(String[] params) {
        if (params.length == 0) {
            return Collections.emptyMap();
        }

        Map<String, Object> result = new HashMap<>();
        for (String param : params) {
            int idx = param.indexOf('=');
            if (idx > 0) {
                result.put(param.substring(0, idx).trim(), param.substring(idx + 1).trim());
            }
        }
        return result.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(result);
    }

    /**
     * 缓存键
     */
    private static class CacheKey {
        private final Method method;
        private final int parameterIndex;

        CacheKey(Method method, int parameterIndex) {
            this.method = method;
            this.parameterIndex = parameterIndex;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            CacheKey cacheKey = (CacheKey) o;
            return parameterIndex == cacheKey.parameterIndex && Objects.equals(method, cacheKey.method);
        }

        @Override
        public int hashCode() {
            return Objects.hash(method, parameterIndex);
        }
    }

    public static class CachedRule {
        private final ValidationRule rule;
        private final List<CachedValidateWith> validators;
        private final PathMatchUtil.CompiledPath compiledPath;

        public CachedRule(ValidationRule rule, List<CachedValidateWith> validators) {
            this.rule = rule;
            this.validators = validators;
            this.compiledPath = PathMatchUtil.compile(rule.path());
        }

        public ValidationRule getRule() {
            return rule;
        }

        public List<CachedValidateWith> getValidators() {
            return validators;
        }

        public PathMatchUtil.CompiledPath getCompiledPath() {
            return compiledPath;
        }
    }

    public static class CachedValidateWith {
        private final ValidateWith validateWith;
        private final Map<String, Object> defaultParams;
        private final List<CachedFieldConfig> fields;

        public CachedValidateWith(ValidateWith validateWith, Map<String, Object> defaultParams,
                                  List<CachedFieldConfig> fields) {
            this.validateWith = validateWith;
            this.defaultParams = defaultParams;
            this.fields = fields;
        }

        public ValidateWith getValidateWith() {
            return validateWith;
        }

        public Map<String, Object> getDefaultParams() {
            return defaultParams;
        }

        public List<CachedFieldConfig> getFields() {
            return fields;
        }
    }

    public static class CachedFieldConfig {
        private final FieldConfig fieldConfig;
        private final Map<String, Object> params;
        private final boolean hasParams;

        public CachedFieldConfig(FieldConfig fieldConfig, Map<String, Object> params, boolean hasParams) {
            this.fieldConfig = fieldConfig;
            this.params = params;
            this.hasParams = hasParams;
        }

        public FieldConfig getFieldConfig() {
            return fieldConfig;
        }

        public Map<String, Object> getParams() {
            return params;
        }

        public boolean hasParams() {
            return hasParams;
        }
    }

    /**
     * 缓存的规则信息
     */
    public static class CachedRuleInfo {

        public static final CachedRuleInfo EMPTY = new CachedRuleInfo(Collections.emptyList(), Collections.emptyMap());

        private final List<ValidationRule> rules;
        private final List<CachedRule> cachedRules;

        // 存储每个类型对应的明确指定路径集合（用于排除）
        private final Map<Class<?>, Set<String>> typeExplicitPaths;
        private final Map<Class<?>, List<PathMatchUtil.CompiledPath>> typeExplicitPathMatchers;

        public CachedRuleInfo(List<CachedRule> cachedRules, Map<Class<?>, Set<String>> typeExplicitPaths) {
            List<ValidationRule> rules = new ArrayList<>(cachedRules.size());
            for (CachedRule cachedRule : cachedRules) {
                rules.add(cachedRule.getRule());
            }
            this.rules = Collections.unmodifiableList(rules);
            this.cachedRules = Collections.unmodifiableList(cachedRules);
            this.typeExplicitPaths = toUnmodifiableSetMap(typeExplicitPaths);
            this.typeExplicitPathMatchers = toUnmodifiableMatcherMap(typeExplicitPaths);
        }

        public List<ValidationRule> getRules() {
            return rules;
        }

        List<CachedRule> getCachedRules() {
            return cachedRules;
        }

        public Map<Class<?>, Set<String>> getTypeExplicitPaths() {
            return typeExplicitPaths;
        }

        public Set<String> getExcludedPaths(Class<?> type) {
            return typeExplicitPaths.getOrDefault(type, Collections.emptySet());
        }

        public List<PathMatchUtil.CompiledPath> getExcludedPathMatchers(Class<?> type) {
            return typeExplicitPathMatchers.getOrDefault(type, Collections.emptyList());
        }

        public boolean isEmpty() {
            return rules.isEmpty();
        }

        private static Map<Class<?>, Set<String>> toUnmodifiableSetMap(Map<Class<?>, Set<String>> source) {
            if (source.isEmpty()) {
                return Collections.emptyMap();
            }

            Map<Class<?>, Set<String>> result = new HashMap<>(source.size());
            for (Map.Entry<Class<?>, Set<String>> entry : source.entrySet()) {
                result.put(entry.getKey(), Collections.unmodifiableSet(entry.getValue()));
            }
            return Collections.unmodifiableMap(result);
        }

        private static Map<Class<?>, List<PathMatchUtil.CompiledPath>> toUnmodifiableMatcherMap(
                Map<Class<?>, Set<String>> source) {
            if (source.isEmpty()) {
                return Collections.emptyMap();
            }

            Map<Class<?>, List<PathMatchUtil.CompiledPath>> result = new HashMap<>(source.size());
            for (Map.Entry<Class<?>, Set<String>> entry : source.entrySet()) {
                List<PathMatchUtil.CompiledPath> matchers = new ArrayList<>(entry.getValue().size());
                for (String path : entry.getValue()) {
                    matchers.add(PathMatchUtil.compile(path));
                }
                result.put(entry.getKey(), Collections.unmodifiableList(matchers));
            }
            return Collections.unmodifiableMap(result);
        }
    }
}
