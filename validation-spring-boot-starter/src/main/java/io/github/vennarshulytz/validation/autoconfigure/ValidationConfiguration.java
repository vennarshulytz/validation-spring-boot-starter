package io.github.vennarshulytz.validation.autoconfigure;

import io.github.vennarshulytz.validation.aop.ValidationPostProcessor;
import io.github.vennarshulytz.validation.config.ValidationProperties;
import io.github.vennarshulytz.validation.core.MethodValidationExecutor;
import io.github.vennarshulytz.validation.core.ValidationEngine;
import io.github.vennarshulytz.validation.core.ValidationRuleCache;
import io.github.vennarshulytz.validation.core.ValidatorRegistry;
import io.github.vennarshulytz.validation.i18n.MessageResolver;
import io.github.vennarshulytz.validation.resolver.ValidationResultArgumentResolver;
import io.github.vennarshulytz.validation.validator.BeanValidationAdapter;
import io.github.vennarshulytz.validation.validator.NoOpBeanValidationAdapter;
import io.github.vennarshulytz.validation.validator.ReflectionBeanValidationAdapter;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.util.ClassUtils;
import org.springframework.lang.Nullable;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * 校验配置
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
@Configuration(proxyBeanMethods = false)
public class ValidationConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ValidatorRegistry validatorRegistry(BeanFactory beanFactory) {
        return new ValidatorRegistry(beanFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    public MessageResolver messageResolver(@Nullable ValidationProperties validationProperties,
                                           @Nullable ResourceBundleMessageSource messageSource) {
        boolean enableI18n = validationProperties != null && validationProperties.isEnableI18n();
        if (enableI18n) {
            if (messageSource == null) {
                messageSource = new ResourceBundleMessageSource();
            }

            List<String> basenames = validationProperties != null
                    ? validationProperties.getMessageBasenames()
                    : java.util.Collections.singletonList(ValidationProperties.DEFAULT_MESSAGE_BASENAME);
            messageSource.addBasenames(basenames.toArray(new String[0]));
            messageSource.setDefaultEncoding("UTF-8");
        }

        return new MessageResolver(messageSource, enableI18n);
    }

    @Bean
    @ConditionalOnMissingBean
    public ValidationEngine validationEngine(ValidatorRegistry validatorRegistry, MessageResolver messageResolver) {
        return new ValidationEngine(validatorRegistry, messageResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public ValidationRuleCache validationRuleCache(@Nullable ValidationProperties validationProperties) {
        // 默认缓存1024个方法参数的规则，可通过配置调整
        long cacheMaximumSize = validationProperties != null
                ? validationProperties.getCacheMaximumSize()
                : ValidationProperties.DEFAULT_CACHE_MAXIMUM_SIZE;
        return new ValidationRuleCache(cacheMaximumSize);
    }

    @Bean
    @ConditionalOnMissingBean
    public BeanValidationAdapter beanValidationAdapter(BeanFactory beanFactory) {
        Object validator = findBeanValidationProvider(beanFactory);
        return validator != null ? new ReflectionBeanValidationAdapter(validator) : new NoOpBeanValidationAdapter();
    }

    @Bean
    @ConditionalOnMissingBean
    public MethodValidationExecutor methodValidationExecutor(ValidationEngine validationEngine,
                                                             ValidationRuleCache validationRuleCache,
                                                             BeanValidationAdapter beanValidationAdapter) {
        return new MethodValidationExecutor(validationEngine, validationRuleCache, beanValidationAdapter);
    }

    private Object findBeanValidationProvider(BeanFactory beanFactory) {
        Object validator = getBeanIfClassPresent(beanFactory, "javax.validation.Validator");
        return validator != null ? validator : getBeanIfClassPresent(beanFactory, "jakarta.validation.Validator");
    }

    private Object getBeanIfClassPresent(BeanFactory beanFactory, String className) {
        try {
            Class<?> validatorType = ClassUtils.forName(className, getClass().getClassLoader());
            return beanFactory.getBean(validatorType);
        } catch (ClassNotFoundException | LinkageError | NoSuchBeanDefinitionException e) {
            return null;
        }
    }

    /**
     * 注册校验后置处理器
     */
    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean
    public static ValidationPostProcessor validationPostProcessor(
            ObjectProvider<ValidationEngine> validationEngineProvider,
            ObjectProvider<ValidationProperties> validationPropertiesProvider,
            ObjectProvider<ValidationRuleCache> validationRuleCacheProvider,
            ObjectProvider<MethodValidationExecutor> methodValidationExecutorProvider) {

        ValidationPostProcessor processor = new ValidationPostProcessor();
        processor.setValidationEngineProvider(validationEngineProvider);
        processor.setValidationPropertiesProvider(validationPropertiesProvider);
        processor.setValidationRuleCacheProvider(validationRuleCacheProvider);
        processor.setMethodValidationExecutorProvider(methodValidationExecutorProvider);
        return processor;
    }

    @Configuration(proxyBeanMethods = false)
    public static class ValidationWebMvcConfigurer implements WebMvcConfigurer {

        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new ValidationResultArgumentResolver());
        }
    }
}
