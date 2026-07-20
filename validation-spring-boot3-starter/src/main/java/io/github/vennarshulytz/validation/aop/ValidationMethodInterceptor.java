package io.github.vennarshulytz.validation.aop;

import io.github.vennarshulytz.validation.config.ValidationProperties;
import io.github.vennarshulytz.validation.core.MethodValidationExecutor;
import io.github.vennarshulytz.validation.core.ValidationEngine;
import io.github.vennarshulytz.validation.core.ValidationRuleCache;
import io.github.vennarshulytz.validation.validator.ValidationResult;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import java.lang.reflect.Method;

/**
 * 校验方法拦截器 - 核心 AOP 逻辑
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
public class ValidationMethodInterceptor implements MethodInterceptor {

    private static final Logger log = LoggerFactory.getLogger(ValidationMethodInterceptor.class);

    private final ObjectProvider<ValidationEngine> validationEngineProvider;
    private final ObjectProvider<ValidationProperties> validationPropertiesProvider;
    private final ObjectProvider<ValidationRuleCache> validationRuleCacheProvider;
    private final ObjectProvider<MethodValidationExecutor> methodValidationExecutorProvider;

    private volatile ValidationProperties validationProperties;
    private volatile MethodValidationExecutor methodValidationExecutor;

    public ValidationMethodInterceptor(
            ObjectProvider<ValidationEngine> validationEngineProvider,
            ObjectProvider<ValidationProperties> validationPropertiesProvider,
            ObjectProvider<ValidationRuleCache> validationRuleCacheProvider,
            ObjectProvider<MethodValidationExecutor> methodValidationExecutorProvider) {
        this.validationEngineProvider = validationEngineProvider;
        this.validationPropertiesProvider = validationPropertiesProvider;
        this.validationRuleCacheProvider = validationRuleCacheProvider;
        this.methodValidationExecutorProvider = methodValidationExecutorProvider;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        Method method = invocation.getMethod();
        Object[] arguments = invocation.getArguments();
        MethodValidationExecutor executor = getMethodValidationExecutor();
        ValidationProperties properties = getValidationProperties();
        ValidationResult result = executor.validate(invocation.getThis(), method, arguments, properties);

        int validationResultIndex = executor.findValidationResultIndex(method.getParameters());
        if (validationResultIndex >= 0) {
            arguments[validationResultIndex] = result;
        } else {
            result.throwIfInvalid();
        }

        if (properties != null && properties.isLogEnabled() && log.isDebugEnabled()) {
            log.debug("Validation completed for {}#{}, errors={}",
                    method.getDeclaringClass().getName(), method.getName(), result.getErrors().size());
        }

        return invocation.proceed();
    }

    private ValidationProperties getValidationProperties() {
        ValidationProperties properties = this.validationProperties;
        if (properties == null) {
            synchronized (this) {
                properties = this.validationProperties;
                if (properties == null) {
                    properties = validationPropertiesProvider.getIfAvailable();
                    this.validationProperties = properties;
                }
            }
        }
        return properties;
    }

    private MethodValidationExecutor getMethodValidationExecutor() {
        MethodValidationExecutor executor = this.methodValidationExecutor;
        if (executor == null) {
            synchronized (this) {
                executor = this.methodValidationExecutor;
                if (executor == null) {
                    executor = methodValidationExecutorProvider != null
                            ? methodValidationExecutorProvider.getIfAvailable()
                            : null;
                    if (executor == null) {
                        executor = new MethodValidationExecutor(validationEngineProvider.getObject(),
                                validationRuleCacheProvider.getObject());
                    }
                    this.methodValidationExecutor = executor;
                }
            }
        }
        return executor;
    }
}
