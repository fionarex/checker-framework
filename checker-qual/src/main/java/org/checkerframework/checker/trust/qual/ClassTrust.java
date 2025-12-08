package org.checkerframework.checker.trust.qual;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.checkerframework.framework.qual.DefaultQualifierInHierarchy;
import org.checkerframework.framework.qual.SubtypeOf;

/** The ClassTrust annotation is used for assigning default trust levels to classes. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@SubtypeOf({})
@Target({ElementType.TYPE_USE})
@DefaultQualifierInHierarchy
public @interface ClassTrust {
  /**
   * The trust level associated with the annotated element.
   *
   * @return the trust level
   */
  int level() default 0;
}
