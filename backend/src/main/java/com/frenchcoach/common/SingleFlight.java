package com.frenchcoach.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Serialises calls to a service method so that lazy "find or create" logic
 * cannot race with itself (two concurrent first requests for the same day).
 * The lock is acquired outside the transaction, which means it is still held
 * while the transaction commits.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SingleFlight {
}
