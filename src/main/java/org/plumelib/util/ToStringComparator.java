package org.plumelib.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.checkerframework.checker.modifiability.qual.IteratorPolyMod;
import org.checkerframework.checker.modifiability.qual.Modifiable;
import org.checkerframework.checker.mustcall.qual.MustCallUnknown;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.checkerframework.checker.signedness.qual.Signed;
import org.checkerframework.dataflow.qual.Pure;

/**
 * A comparator that orders values based on the lexicographic ordering of their toString().
 *
 * <p>It handles null values, sorting them according to their printed representation "null".
 */
// Once https://github.com/typetools/checker-framework/issues/1970 is fixed, Comparator's type
// argument should be marked as @Contravariant and this should be declared as "extends
// Comparator<@Nullable Object>".
public final class ToStringComparator implements Comparator<Object> {
  /** The unique instance (this class is a singleton). */
  public static final ToStringComparator INSTANCE = new ToStringComparator();

  /**
   * The unique instance (this class is a singleton).
   *
   * @deprecated use {@link #INSTANCE}
   */
  @Deprecated(since = "2026-09-15")
  // @SuppressWarnings("PMD.FieldNamingConventions")
  public static final ToStringComparator instance = INSTANCE;

  /** Creates a ToStringComparator. */
  private ToStringComparator() {}

  @SuppressWarnings("allcheckers:purity.call") // deterministic up to equals
  @Override
  @Pure
  public int compare(@MustCallUnknown Object o1, @MustCallUnknown Object o2) {
    return Objects.toString(o1).compareTo(Objects.toString(o2));
  }

  /**
   * Returns a copy of the input, sorted according to the elements' {@code toString()}.
   *
   * @param <T> the type of the elements
   * @param in a set of elements
   * @return the elements, sorted according to {@code toString()}
   */
  @SuppressWarnings("nullness:argument") // Comparator should be @Contravariant.
  public static <T extends @Nullable @Signed Object> @Modifiable @IteratorPolyMod List<T> sorted(
      Iterable<T> in) {
    List<T> result = new ArrayList<>();
    for (T object : in) {
      result.add(object);
    }
    result.sort(INSTANCE);
    return result;
  }
}
