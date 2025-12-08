package org.checkerframework.checker.trust;

import java.lang.annotation.Annotation;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import org.checkerframework.checker.initialization.qual.UnderInitialization;
import org.checkerframework.checker.trust.qual.ClassTrust;
import org.checkerframework.checker.trust.qual.Trust;
import org.checkerframework.common.basetype.BaseAnnotatedTypeFactory;
import org.checkerframework.common.basetype.BaseTypeChecker;
import org.checkerframework.framework.type.MostlyNoElementQualifierHierarchy;
import org.checkerframework.framework.type.QualifierHierarchy;
import org.checkerframework.framework.util.DefaultQualifierKindHierarchy;
import org.checkerframework.framework.util.QualifierKind;
import org.checkerframework.framework.util.QualifierKindHierarchy;
import org.checkerframework.javacutil.AnnotationBuilder;
import org.checkerframework.javacutil.AnnotationUtils;

/** Annotated type factory for the Trust Checker. */
public class TrustAnnotatedTypeFactory extends BaseAnnotatedTypeFactory {

  /** AnnotationMirror for {@link Trust}. */
  protected final AnnotationMirror TRUST;

  /** Cache for class trust levels. */
  private final Map<TypeElement, Integer> classTrustLevels = new HashMap<>();

  /**
   * Creates a {@link TrustAnnotatedTypeFactory}.
   *
   * @param checker the trust checker
   */
  @SuppressWarnings("this-escape")
  public TrustAnnotatedTypeFactory(BaseTypeChecker checker) {
    super(checker);
    TRUST = AnnotationBuilder.fromClass(elements, Trust.class);
    this.postInit();
  }

  /**
   * Returns the supported type qualifiers for the Trust Checker.
   *
   * @return the supported type qualifiers
   */
  @Override
  protected Set<Class<? extends Annotation>> createSupportedTypeQualifiers() {
    Set<Class<? extends Annotation>> qualifiers = getBundledTypeQualifiers(Trust.class);
    qualifiers.remove(ClassTrust.class);
    return qualifiers;
  }

  /**
   * Gets the trust level from the annotation element values.
   *
   * @param elementValues the map of annotation element values
   * @return the trust level
   */
  protected int getLevel(
      Map<? extends ExecutableElement, ? extends AnnotationValue> elementValues) {
    for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry :
        elementValues.entrySet()) {
      if (entry.getKey().getSimpleName().toString().equals("level")) {
        return (Integer) entry.getValue().getValue();
      }
    }
    return 0;
  }

  /**
   * Returns the trust level for a class, using @ClassTrust if present, otherwise 0.
   *
   * @param classElement the collection of annotation mirrors on the class element
   * @return the trust level for the class
   */
  public int getClassTrustLevel(Collection<? extends AnnotationMirror> classElement) {
    if (classElement == null) {
      return 0;
    }
    TypeElement typeElement = null;
    for (AnnotationMirror am : classElement) {
      Element e = am.getAnnotationType().asElement();
      if (e instanceof TypeElement) {
        typeElement = (TypeElement) e;
        break;
      }
    }
    if (typeElement == null) {
      return 0;
    }
    if (classTrustLevels.containsKey(typeElement)) {
      return classTrustLevels.get(typeElement);
    }
    AnnotationMirror classTrustAnno =
        AnnotationUtils.getAnnotationByClass(classElement, ClassTrust.class);
    int level = 0;
    if (classTrustAnno != null) {
      level = getLevel(classTrustAnno.getElementValues());
    }
    classTrustLevels.put(typeElement, level);
    return level;
  }

  /**
   * Returns the minimum of two integers.
   *
   * @param a the first integer
   * @param b the second integer
   * @return the smaller of {@code a} and {@code b}
   */
  protected int min(int a, int b) {
    return a < b ? a : b;
  }

  /**
   * Returns the maximum of two integers.
   *
   * @param a the first integer
   * @param b the second integer
   * @return the larger of {@code a} and {@code b}
   */
  protected int max(int a, int b) {
    return a > b ? a : b;
  }

  /**
   * Creates qualifier hierarchy
   *
   * @return the TrustQualifierHierarchy, subclass of MostlyNoElementQualifierHierarchy
   */
  @Override
  protected QualifierHierarchy createQualifierHierarchy() {
    return new TrustQualifierHierarchy(getSupportedTypeQualifiers(), elements);
  }

  /** Heavily inspired by fenum checker's approach to handling createQualifierHierarchy(). */
  protected class TrustQualifierHierarchy extends MostlyNoElementQualifierHierarchy {
    /**
     * Qualifier Hierarchy for the Trust Checker
     *
     * @param qualifierClasses the collection of qualifier annotation classes that participate in
     *     the hierarchy
     * @param elements utility for operating on program elements
     */
    public TrustQualifierHierarchy(
        Collection<Class<? extends Annotation>> qualifierClasses, Elements elements) {
      super(qualifierClasses, elements, TrustAnnotatedTypeFactory.this);
    }

    /**
     * Creates the {@link QualifierKindHierarchy} for trust qualifiers. This implementation uses
     * {@link DefaultQualifierKindHierarchy} with {@code @Trust} as the root qualifier.
     *
     * @param qualifierClasses the set of qualifier annotation classes
     * @return a {@link DefaultQualifierKindHierarchy} rooted at {@code @Trust}
     */
    @Override
    protected QualifierKindHierarchy createQualifierKindHierarchy(
        @UnderInitialization TrustQualifierHierarchy this,
        Collection<Class<? extends Annotation>> qualifierClasses) {
      return new DefaultQualifierKindHierarchy(qualifierClasses, Trust.class);
    }

    /**
     * Determines whether one annotation is a subtype of another. In this hierarchy, subtyping is
     * defined strictly by annotation equality.
     *
     * @param subAnno the potential subtype annotation
     * @param subKind the qualifier kind of {@code subAnno}
     * @param superAnno the potential supertype annotation
     * @param superKind the qualifier kind of {@code superAnno}
     * @return {@code true} if the annotations are identical; {@code false} otherwise
     */
    @Override
    protected boolean isSubtypeWithElements(
        AnnotationMirror subAnno,
        QualifierKind subKind,
        AnnotationMirror superAnno,
        QualifierKind superKind) {
      return getLevel(subAnno.getElementValues()) <= getLevel(superAnno.getElementValues());
    }

    /**
     * Computes the least upper bound (LUB) of two annotations. If the annotations are identical,
     * the LUB is that annotation; otherwise, the default {@code @Trust} qualifier is returned.
     *
     * @param a1 the first annotation
     * @param k1 the qualifier kind of {@code a1}
     * @param a2 the second annotation
     * @param k2 the qualifier kind of {@code a2}
     * @param lubKind the qualifier kind representing the LUB
     * @return the LUB annotation
     */
    @Override
    protected AnnotationMirror leastUpperBoundWithElements(
        AnnotationMirror a1,
        QualifierKind k1,
        AnnotationMirror a2,
        QualifierKind k2,
        QualifierKind lubKind) {
      return min(getLevel(a1.getElementValues()), getLevel(a2.getElementValues()))
              == getLevel(a1.getElementValues())
          ? a1
          : a2;
    }

    /**
     * Computes the greatest lower bound (GLB) of two annotations. If the annotations are identical,
     * the GLB is that annotation; otherwise, the default {@code @Trust} qualifier is returned.
     *
     * @param a1 the first annotation
     * @param k1 the qualifier kind of {@code a1}
     * @param a2 the second annotation
     * @param k2 the qualifier kind of {@code a2}
     * @param glbKind the qualifier kind representing the GLB
     * @return the GLB annotation
     */
    @Override
    protected AnnotationMirror greatestLowerBoundWithElements(
        AnnotationMirror a1,
        QualifierKind k1,
        AnnotationMirror a2,
        QualifierKind k2,
        QualifierKind glbKind) {
      return max(getLevel(a1.getElementValues()), getLevel(a2.getElementValues()))
              == getLevel(a1.getElementValues())
          ? a1
          : a2;
    }
  }
}
