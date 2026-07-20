package io.github.vennarshulytz.validation.validator;// package io.github.vennarshulytz.validation.validator;

import java.lang.reflect.Method;

/**
 * Bean Validation bridge used when no Bean Validation provider is configured.
 *
 * @author vennarshulytz
 * @since 1.4.0
 */
public class NoOpBeanValidationAdapter implements BeanValidationAdapter {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public void validateMethodParameters(Object target, Method method, Object[] arguments, ValidationResult result) {
        // No Bean Validation provider configured.
    }
}
