package io.github.vennarshulytz.validation.validator;

import java.lang.reflect.Method;

/**
 * Optional bridge for Bean Validation implementations.
 *
 * @author vennarshulytz
 * @since 1.4.0
 */
public interface BeanValidationAdapter {

    boolean isAvailable();

    void validateMethodParameters(Object target, Method method, Object[] arguments, ValidationResult result);
}
