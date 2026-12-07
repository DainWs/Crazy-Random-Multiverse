package com.dainws.games.crm.usecase.dto;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/** The action carries the fields that its type requires (CON-16, CON-37). */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RequiredActionFieldsValidator.class)
public @interface RequiredActionFields {
	String message() default "exception.request.malformed";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
