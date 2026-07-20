package io.github.vennarshulytz.validation.core;

import io.github.vennarshulytz.validation.annotation.ValidateWith;
import io.github.vennarshulytz.validation.config.ValidationProperties;
import io.github.vennarshulytz.validation.validator.BeanValidationAdapter;
import io.github.vennarshulytz.validation.validator.NoOpBeanValidationAdapter;
import io.github.vennarshulytz.validation.validator.ValidationResult;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

/**
 * Shared method validation workflow used by Spring Boot starters and direct integrations.
 *
 * @author vennarshulytz
 * @since 1.4.0
 */
public class MethodValidationExecutor {

    private final ValidationEngine validationEngine;
    private final ValidationRuleCache validationRuleCache;
    private final BeanValidationAdapter beanValidationAdapter;
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    public MethodValidationExecutor(ValidationEngine validationEngine, ValidationRuleCache validationRuleCache) {
        this(validationEngine, validationRuleCache, new NoOpBeanValidationAdapter());
    }

    public MethodValidationExecutor(ValidationEngine validationEngine, ValidationRuleCache validationRuleCache,
                                    BeanValidationAdapter beanValidationAdapter) {
        this.validationEngine = validationEngine;
        this.validationRuleCache = validationRuleCache;
        this.beanValidationAdapter = beanValidationAdapter == null
                ? new NoOpBeanValidationAdapter()
                : beanValidationAdapter;
    }

    public ValidationResult validate(Object target, Method method, Object[] arguments, ValidationProperties properties) {
        ValidationMode mode = properties != null ? properties.getMode() : ValidationMode.FAIL_FAST;
        boolean enableI18n = properties != null && properties.isEnableI18n();
        ValidationContext context = new ValidationContext(mode, enableI18n);

        Parameter[] parameters = method.getParameters();
        String[] paramNames = parameterNameDiscoverer.getParameterNames(method);
        int validationResultIndex = findValidationResultIndex(parameters);

        for (int i = 0; i < parameters.length; i++) {
            if (i == validationResultIndex) {
                continue;
            }

            Parameter parameter = parameters[i];
            Object argument = arguments[i];
            String paramName = (paramNames != null && paramNames.length > i)
                    ? paramNames[i]
                    : "arg" + i;

            if (argument != null) {
                ValidationRuleCache.CachedRuleInfo cachedRuleInfo = validationRuleCache.get(method, i, parameter);
                if (cachedRuleInfo != ValidationRuleCache.CachedRuleInfo.EMPTY) {
                    context.setCachedRuleInfo(cachedRuleInfo);
                    validationEngine.validate(argument, context);
                }
            }

            if (context.getResult().shouldStop()) {
                break;
            }

            processValidateWithAnnotations(parameter, argument, paramName, context);

            if (context.getResult().shouldStop()) {
                break;
            }
        }

        if (!context.getResult().shouldStop() && beanValidationAdapter.isAvailable()) {
            beanValidationAdapter.validateMethodParameters(target, method, arguments, context.getResult());
        }

        return context.getResult();
    }

    public int findValidationResultIndex(Parameter[] parameters) {
        for (int i = 0; i < parameters.length; i++) {
            if (ValidationResult.class.isAssignableFrom(parameters[i].getType())) {
                return i;
            }
        }
        return -1;
    }

    private void processValidateWithAnnotations(Parameter parameter, Object argument,
                                                String paramName, ValidationContext context) {
        for (Annotation annotation : parameter.getAnnotations()) {
            ValidateWith validateWith = annotation.annotationType().getAnnotation(ValidateWith.class);
            if (validateWith != null) {
                validationEngine.validateSimpleParam(argument, paramName, validateWith, annotation, context);

                if (context.getResult().shouldStop()) {
                    break;
                }
            }
        }
    }
}
