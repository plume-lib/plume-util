package org.plumelib.util;

import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;
import org.checkerframework.checker.initialization.qual.UnknownInitialization;
import org.checkerframework.checker.lock.qual.GuardSatisfied;
import org.checkerframework.checker.modifiability.qual.Shrinkable;
import org.checkerframework.checker.modifiability.qual.Unshrinkable;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.checkerframework.checker.nullness.qual.RequiresNonNull;
import org.checkerframework.dataflow.qual.SideEffectsOnly;

/**
 * Given two sorted iterators, this class returns a new iterator that pairs equal elements of the
 * inputs, according to the sort order or the given comparator. If an element has no equal element
 * in the other iterator, then the element is paired with null.
 *
 * <p>Neither input iterator is permitted to yield null, because a pair uses null to mean that an
 * element has no equal element in the other iterator. If an input iterator yields null, then after
 * {@link #next} returns the pair that contains the element that precedes the null element in that
 * iterator (or immediately, if the null element is that iterator's first element), {@link #hasNext}
 * returns true and each call to {@link #next} throws a {@link NullPointerException}. The
 * OrderedPairIterator never returns the remaining elements of either input iterator. For example,
 * if the inputs are [3, null] and [1, 5], then {@link #next} returns (null,1) and (3,null) and then
 * throws; it never returns 5.
 *
 * <p>For example, suppose that the inputs are
 *
 * <pre>
 *   [1, 2, 3, 5] and
 *   [1, 3, 5, 7, 9].
 * </pre>
 *
 * <p>Then the output is
 *
 * <pre>
 *   [(1,1), (2,null), (3,3), (5,5), (null,7), (null, 9)].
 * </pre>
 *
 * <p>(This operation is similar to, but not the same as, the operation called "zipping".)
 *
 * <p>In some cases this is just the right abstraction. But in some cases it's appropriate to use
 * set intersection/difference instead.
 *
 * @param <T> the element type of each component iterator; this OrderedPairIterator has elements of
 *     type {@code IPair<T,T>}
 */
// T need not extend Comparable<? super T>, because a comparator can be passed in.
// TODO: Make this use IPair instead?
public class OrderedPairIterator<T extends Object>
    implements Iterator<IPair<@Nullable T, @Nullable T>> {

  /** The iterator for first elements of pairs. */
  private Iterator<T> itor1;

  /** The iterator for second elements of pairs. */
  private Iterator<T> itor2;

  /** The next element to be read by itor1, or null if itor1 has no more elements. */
  private @Nullable T next1;

  /** The next element to be read by itor2, or null if itor2 has no more elements. */
  private @Nullable T next2;

  /**
   * True if itor1 has yielded null. Then next1 is null, and {@link #next} throws a {@link
   * NullPointerException}, because it cannot order null with respect to other elements.
   */
  private boolean itor1YieldedNull;

  /**
   * True if itor2 has yielded null. Then next2 is null, and {@link #next} throws a {@link
   * NullPointerException}, because it cannot order null with respect to other elements.
   */
  private boolean itor2YieldedNull;

  /**
   * The comparator to be used to compare elements from the two iterators, to determine whether they
   * match. Null to use the natural comparison.
   */
  private @Nullable Comparator<? super T> comparator;

  /**
   * Creates an iterator that pairs equal elements of {@code itor1} and {@code itor2}, according to
   * their natural ordering. If an element has no equal element in the other iterator, then the
   * iterator pairs the element with null.
   *
   * <p>Each element of {@code itor1} must be a {@link Comparable} whose {@code compareTo} method
   * accepts the elements of {@code itor2}, as when {@code T} implements {@code Comparable<? super
   * T>}. Otherwise, {@link #next} throws a {@link ClassCastException} when it compares an element
   * of {@code itor1} with an element of {@code itor2}. To pair elements that are not {@code
   * Comparable}, use the constructor that takes a {@link Comparator}.
   *
   * <p>This constructor cannot require at compile time that {@code T} implements {@code
   * Comparable}, because a constructor cannot further bound the class's type parameter {@code T}.
   * The static factory method {@link #of} does require it.
   *
   * @param itor1 iterator for first elements of pairs
   * @param itor2 iterator for second elements of pairs
   */
  public @Unshrinkable OrderedPairIterator(Iterator<T> itor1, Iterator<T> itor2) {
    this.itor1 = itor1;
    this.itor2 = itor2;
    setnext1();
    setnext2();
  }

  /**
   * Returns an iterator that pairs equal elements of {@code itor1} and {@code itor2}, according to
   * their natural ordering. If an element has no equal element in the other iterator, then the
   * iterator pairs the element with null.
   *
   * <p>This method behaves like the two-argument constructor, except that it requires at compile
   * time that {@code T} implements {@code Comparable<? super T>}.
   *
   * @param <T> the element type of {@code itor1} and {@code itor2}
   * @param itor1 iterator for first elements of pairs
   * @param itor2 iterator for second elements of pairs
   * @return an iterator that pairs equal elements of {@code itor1} and {@code itor2}
   */
  public static <T extends Comparable<? super T>> OrderedPairIterator<T> of(
      Iterator<T> itor1, Iterator<T> itor2) {
    return new OrderedPairIterator<>(itor1, itor2);
  }

  /**
   * Creates an iterator that pairs equal elements of {@code itor1} and {@code itor2}, according to
   * {@code comparator}. If an element has no equal element in the other iterator, then the iterator
   * pairs the element with null.
   *
   * @param itor1 iterator for first elements of pairs
   * @param itor2 iterator for second elements of pairs
   * @param comparator determines whether two elements are equal and should be paired together
   */
  public @Unshrinkable OrderedPairIterator(
      Iterator<T> itor1, Iterator<T> itor2, Comparator<? super T> comparator) {
    this(itor1, itor2);
    this.comparator = comparator;
  }

  /**
   * Set the next1 variable to the next element of itor1, or to null if itor1 has no more elements.
   * Set itor1YieldedNull to true if itor1 yields null.
   */
  @RequiresNonNull("itor1")
  @SideEffectsOnly("this")
  private void setnext1(@GuardSatisfied @UnknownInitialization OrderedPairIterator<T> this) {
    if (itor1.hasNext()) {
      next1 = itor1.next();
      // The type system forbids a null element, but an unchecked client can supply one.
      itor1YieldedNull = (next1 == null);
    } else {
      next1 = null;
    }
  }

  /**
   * Set the next2 variable to the next element of itor2, or to null if itor2 has no more elements.
   * Set itor2YieldedNull to true if itor2 yields null.
   */
  @RequiresNonNull("itor2")
  @SideEffectsOnly("this")
  private void setnext2(@GuardSatisfied @UnknownInitialization OrderedPairIterator<T> this) {
    if (itor2.hasNext()) {
      next2 = itor2.next();
      // The type system forbids a null element, but an unchecked client can supply one.
      itor2YieldedNull = (next2 == null);
    } else {
      next2 = null;
    }
  }

  // Have the caller do this directly, probably.
  // public OrderedPairIterator(Set s1, Set s2) {
  //   this((new TreeSet(s1)).iterator(), (new TreeSet(s2)).iterator());
  // }
  @Override
  public boolean hasNext(@GuardSatisfied OrderedPairIterator<T> this) {
    return (next1 != null) || (next2 != null) || itor1YieldedNull || itor2YieldedNull;
  }

  /**
   * Returns an element of the first iterator, paired with null.
   *
   * @return an element of the first iterator, paired with null
   */
  @SideEffectsOnly("this")
  private IPair<@Nullable T, @Nullable T> return1(@GuardSatisfied OrderedPairIterator<T> this) {
    IPair<@Nullable T, @Nullable T> result =
        IPair.<@Nullable T, @Nullable T>of(next1, (@Nullable T) null);
    setnext1();
    return result;
  }

  /**
   * Returns a pair of null and an element of the second iterator.
   *
   * @return a pair of null and an element of the second iterator
   */
  @SideEffectsOnly("this")
  private IPair<@Nullable T, @Nullable T> return2(@GuardSatisfied OrderedPairIterator<T> this) {
    IPair<@Nullable T, @Nullable T> result =
        IPair.<@Nullable T, @Nullable T>of((@Nullable T) null, next2);
    setnext2();
    return result;
  }

  /**
   * Returns a pair containing an element from each iterator.
   *
   * @return a pair containing an element from each iterator
   */
  @SideEffectsOnly("this")
  private IPair<@Nullable T, @Nullable T> returnboth(@GuardSatisfied OrderedPairIterator<T> this) {
    IPair<@Nullable T, @Nullable T> result = IPair.<@Nullable T, @Nullable T>of(next1, next2);
    setnext1();
    setnext2();
    return result;
  }

  @Override
  @SuppressWarnings({
    "allcheckers:purity.unknown.sideeffectsonly", // Comparator.compare unannotated
    "PMD.AvoidThrowingNullPointerException", // an input iterator yielded null
  })
  public IPair<@Nullable T, @Nullable T> next(@GuardSatisfied OrderedPairIterator<T> this) {
    if (itor1YieldedNull) {
      throw new NullPointerException("OrderedPairIterator: the first input iterator yielded null");
    }
    if (itor2YieldedNull) {
      throw new NullPointerException("OrderedPairIterator: the second input iterator yielded null");
    }
    if (next1 == null) {
      if (next2 == null) {
        throw new NoSuchElementException();
      } else {
        return return2();
      }
    } else {
      if (next2 == null) {
        return return1();
      } else {
        int comparison;
        // Either each element of itor1 is a Comparable that accepts the elements of itor2, or else
        // a comparator was passed in.
        if (comparator == null) {
          @SuppressWarnings("unchecked")
          Comparable<@NonNull T> cble1 = (Comparable<@NonNull T>) next1;
          comparison = cble1.compareTo(next2);
        } else {
          comparison = comparator.compare(next1, next2);
        }
        if (comparison < 0) {
          return return1();
        } else if (comparison > 0) {
          return return2();
        } else {
          return returnboth();
        }
      }
    }
  }

  @Override
  public void remove(@Shrinkable @GuardSatisfied OrderedPairIterator<T> this) {
    throw new UnsupportedOperationException();
  }
}
