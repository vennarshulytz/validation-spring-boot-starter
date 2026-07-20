package io.github.vennarshulytz.validation.validator;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Set;

/**
 * Reflection based bridge for javax.validation and jakarta.validation.
 *
 * @author vennarshulytz
 * @since 1.4.0
 */
public class ReflectionBeanValidationAdapter implements BeanValidationAdapter {

    private final Object executableValidator;
    private final Method validateParametersMethod;

    public ReflectionBeanValidationAdapter(Object validator) {
        try {
            Method forExecutables = validator.getClass().getMethod("forExecutables");
            this.executableValidator = forExecutables.invoke(validator);
            this.validateParametersMethod = findValidateParametersMethod(executableValidator.getClass());
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to initialize Bean Validation adapter", e);
        }
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void validateMethodParameters(Object target, Method method, Object[] arguments, ValidationResult result) {
        try {
            Object violations = validateParametersMethod.invoke(executableValidator, target, method, arguments);
            if (!(violations instanceof Set<?>)) {
                return;
            }

            for (Object violation : (Set<?>) violations) {
                result.addError(readPath(violation), readMessage(violation), readInvalidValue(violation),
                        readConstraintCode(violation));
                if (result.shouldStop()) {
                    return;
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to invoke Bean Validation provider", e);
        }
    }

    private static Method findValidateParametersMethod(Class<?> executableValidatorType) throws NoSuchMethodException {
        for (Method method : executableValidatorType.getMethods()) {
            if ("validateParameters".equals(method.getName()) && method.getParameterTypes().length == 3) {
                return method;
            }
        }
        throw new NoSuchMethodException("validateParameters");
    }

    private static String readPath(Object violation) {
        Object value = invokeNoArg(violation, "getPropertyPath");
        return value == null ? "root" : value.toString();
    }

    private static String readMessage(Object violation) {
        Object value = invokeNoArg(violation, "getMessage");
        return value == null ? "Bean Validation failed" : value.toString();
    }

    private static Object readInvalidValue(Object violation) {
        return invokeNoArg(violation, "getInvalidValue");
    }

    private static String readConstraintCode(Object violation) {
        Object descriptor = invokeNoArg(violation, "getConstraintDescriptor");
        Object annotation = descriptor == null ? null : invokeNoArg(descriptor, "getAnnotation");
        return annotation instanceof Annotation
                ? ((Annotation) annotation).annotationType().getSimpleName()
                : "BeanValidation";
    }

    private static Object invokeNoArg(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Exception e) {
            return null;
        }
    }
}
