package org.checkerframework.checker.trust;

import org.checkerframework.common.basetype.BaseTypeChecker;
import org.checkerframework.common.basetype.BaseTypeVisitor;

/** A type-checker plug-in for the Trust type system. */
public class TrustChecker extends BaseTypeChecker {

  /** Constructs a TrustChecker. */
  public TrustChecker() {
    super();
  }

  @Override
  protected BaseTypeVisitor<?> createSourceVisitor() {
    return new TrustVisitor(this);
  }
}
