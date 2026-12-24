package dev.forge.playground.todo;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * For optional fields (PATCH): null means "leave unchanged"; any other value must not be blank.
 * "Blank" means exactly what {@code @NotBlank} means, so POST, PUT and PATCH agree on every title.
 * TitleValidationPropertiesTests checks that agreement on thousands of generated titles.
 */
@Documented
@Constraint(validatedBy = NullOrNotBlank.NullOrNotBlankValidator.class)
@Target({FIELD, METHOD, PARAMETER})
@Retention(RUNTIME)
public @interface NullOrNotBlank {

    String message() default "must not be blank";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class NullOrNotBlankValidator implements ConstraintValidator<NullOrNotBlank, CharSequence> {
        @Override
        public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
            return value == null || !value.toString().isBlank();
        }
    }
}
