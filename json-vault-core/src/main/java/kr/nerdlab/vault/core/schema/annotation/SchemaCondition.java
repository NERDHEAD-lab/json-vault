package kr.nerdlab.vault.core.schema.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface SchemaCondition {
    SchemaProperty ifFulFilled();
    SchemaProperty[] thenExpect() default {};
    SchemaProperty[] elseExpect() default {};
}