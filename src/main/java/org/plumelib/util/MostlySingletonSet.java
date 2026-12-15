package org.plumelib.util;

import java.util.LinkedHashSet;
import org.checkerframework.checker.lock.qual.GuardSatisfied;
import org.checkerframework.checker.modifiability.qual.Growable;
import org.checkerframework.checker.modifiability.qual.IteratorPolyMod;
import org.checkerframework.checker.modifiability.qual.Unshrinkable;
import org.checkerframework.checker.signedness.qual.UnknownSignedness;
import org.checkerframework.dataflow.qual.SideEffectsOnly;

/**
 * A set that is more efficient than HashSet for 0 and 1 elements. Uses {@code Objects.equals} for
 * object comparison and a {@link LinkedHashSet} for backing storage.
 *
 * <p>Usually, you should use {@link ArraySet} instead. The advantage of this over {@link ArraySet}
 * is that this is efficient for large sets.
 *
 * @param <T> the type of elements of the set
 */
@SuppressWarnings("ExtendsObject")
public final class MostlySingletonSet<T extends Object> extends AbstractMostlySingletonSet<T> {

  /** Create a MostlySingletonSet. */
  public @IteratorPolyMod @Growable @Unshrinkable MostlySingletonSet() {
    super(State.EMPTY);
  }

  /**
   * Create a MostlySingletonSet containing one value.
   *
   * @param value the single element of the set
   */
  public @IteratorPolyMod @Growable @Unshrinkable MostlySingletonSet(T value) {
    super(State.SINGLETON, value);
  }

  @Override
  @SuppressWarnings("lock:method.invocation") // #979?
  public boolean add(@Growable @GuardSatisfied MostlySingletonSet<T> this, T e) {
    return switch (state) {
      case EMPTY -> {
        state = State.SINGLETON;
        value = e;
        yield true;
      }
      case SINGLETON -> {
        assert value != null : "@AssumeAssertion(nullness): SINGLETON => value != null";
        if (value.equals(e)) {
          yield false;
        }
        makeNonSingleton();
        assert set != null : "@AssumeAssertion(nullness): set != null after makeNonSingleton";
        yield set.add(e);
      }
      case ANY -> {
        assert set != null : "@AssumeAssertion(nullness): ANY => set != null";
        yield set.add(e);
      }
      default -> throw new IllegalStateException("Unhandled state " + state);
    };
  }

  /** Switch the representation of this from SINGLETON to ANY. */
  @SideEffectsOnly("this")
  private void makeNonSingleton() {
    // Populate the new set before storing it in `this.set`.  A call on `this.set` after storing a
    // new object in it would be a side effect on the new object, which `@SideEffectsOnly("this")`
    // does not permit, because a field of the new object might be an object that existed before
    // the call.
    // The state is changed only after population succeeds, so that `this` remains a valid
    // singleton if `newSet.add()` calls back into `this` or throws an exception.
    LinkedHashSet<T> newSet = new LinkedHashSet<>();
    assert value != null : "@AssumeAssertion(nullness): SINGLETON => value != null";
    newSet.add(value);
    state = State.ANY;
    set = newSet;
    value = null;
  }

  @Override
  public boolean contains(
      @GuardSatisfied MostlySingletonSet<T> this, @GuardSatisfied @UnknownSignedness Object o) {
    return switch (state) {
      case EMPTY -> false;
      case SINGLETON -> {
        assert value != null : "@AssumeAssertion(nullness): SINGLETON => value != null";
        yield value.equals(o);
      }
      case ANY -> {
        assert set != null : "@AssumeAssertion(nullness): set initialized before";
        yield set.contains(o);
      }
      default -> {
        throw new IllegalStateException("Unhandled state " + state);
      }
    };
  }
}
