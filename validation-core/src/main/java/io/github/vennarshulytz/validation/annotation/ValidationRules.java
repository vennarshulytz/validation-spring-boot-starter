package io.github.vennarshulytz.validation.annotation;

import io.github.vennarshulytz.validation.template.ValidationRuleTemplate;

import java.lang.annotation.*;

/**
 * 校验规则集注解
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
@Target({ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ValidationRules {

    /**
     * 校验规则模板类
     */
    Class<? extends ValidationRuleTemplate> template() default ValidationRuleTemplate.class;

    /**
     * 组合多个校验规则模板，按声明顺序追加到当前规则之后。
     */
    Class<? extends ValidationRuleTemplate>[] templates() default {};

    /**
     * 排除指定模板中的规则。适用于复用通用模板时禁用个别模板片段。
     */
    Class<? extends ValidationRuleTemplate>[] excludeTemplates() default {};

    /**
     * 排除指定 id 的规则。仅对设置了 {@link ValidationRule#id()} 的规则生效。
     */
    String[] excludeRuleIds() default {};

    /**
     * 校验规则列表
     */
    ValidationRule[] value() default {};
}
