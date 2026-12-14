package org.plumelib.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import org.checkerframework.checker.lock.qual.GuardSatisfied;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.checkerframework.common.value.qual.ArrayLen;
import org.junit.jupiter.api.Test;

/** Test the OrderedPairIterator class. */
final class OrderedPairIteratorTest {

  OrderedPairIteratorTest() {}

  @Test
  void testOrderedPairIterator() {
    final int NULL = -2222;

    ArrayList<Integer> ones = new ArrayList<>();
    for (int i = 1; i <= 30; i++) {
      ones.add(i);
    }
    ArrayList<Integer> twos = new ArrayList<>();
    for (int i = 2; i <= 30; i += 2) {
      twos.add(i);
    }
    ArrayList<Integer> threes = new ArrayList<>();
    for (int i = 3; i <= 30; i += 3) {
      threes.add(i);
    }

    compareOrderedPairIterator(
        new OrderedPairIterator<>(ones.iterator(), ones.iterator()),
        new int[][] {
          {1, 1}, {2, 2}, {3, 3}, {4, 4}, {5, 5}, {6, 6}, {7, 7}, {8, 8}, {9, 9}, {10, 10},
          {11, 11}, {12, 12}, {13, 13}, {14, 14}, {15, 15}, {16, 16}, {17, 17}, {18, 18}, {19, 19},
          {20, 20}, {21, 21}, {22, 22}, {23, 23}, {24, 24}, {25, 25}, {26, 26}, {27, 27}, {28, 28},
          {29, 29}, {30, 30},
        });

    compareOrderedPairIterator(
        new OrderedPairIterator<>(ones.iterator(), twos.iterator()),
        new int[][] {
          {1, NULL},
          {2, 2},
          {3, NULL},
          {4, 4},
          {5, NULL},
          {6, 6},
          {7, NULL},
          {8, 8},
          {9, NULL},
          {10, 10},
          {11, NULL},
          {12, 12},
          {13, NULL},
          {14, 14},
          {15, NULL},
          {16, 16},
          {17, NULL},
          {18, 18},
          {19, NULL},
          {20, 20},
          {21, NULL},
          {22, 22},
          {23, NULL},
          {24, 24},
          {25, NULL},
          {26, 26},
          {27, NULL},
          {28, 28},
          {29, NULL},
          {30, 30},
        });

    compareOrderedPairIterator(
        new OrderedPairIterator<>(twos.iterator(), ones.iterator()),
        new int[][] {
          {NULL, 1},
          {2, 2},
          {NULL, 3},
          {4, 4},
          {NULL, 5},
          {6, 6},
          {NULL, 7},
          {8, 8},
          {NULL, 9},
          {10, 10},
          {NULL, 11},
          {12, 12},
          {NULL, 13},
          {14, 14},
          {NULL, 15},
          {16, 16},
          {NULL, 17},
          {18, 18},
          {NULL, 19},
          {20, 20},
          {NULL, 21},
          {22, 22},
          {NULL, 23},
          {24, 24},
          {NULL, 25},
          {26, 26},
          {NULL, 27},
          {28, 28},
          {NULL, 29},
          {30, 30},
        });

    compareOrderedPairIterator(
        new OrderedPairIterator<>(ones.iterator(), threes.iterator()),
        new int[][] {
          {1, NULL},
          {2, NULL},
          {3, 3},
          {4, NULL},
          {5, NULL},
          {6, 6},
          {7, NULL},
          {8, NULL},
          {9, 9},
          {10, NULL},
          {11, NULL},
          {12, 12},
          {13, NULL},
          {14, NULL},
          {15, 15},
          {16, NULL},
          {17, NULL},
          {18, 18},
          {19, NULL},
          {20, NULL},
          {21, 21},
          {22, NULL},
          {23, NULL},
          {24, 24},
          {25, NULL},
          {26, NULL},
          {27, 27},
          {28, NULL},
          {29, NULL},
          {30, 30},
        });

    compareOrderedPairIterator(
        new OrderedPairIterator<>(twos.iterator(), threes.iterator()),
        new int[][] {
          {2, NULL},
          {NULL, 3},
          {4, NULL},
          {6, 6},
          {8, NULL},
          {NULL, 9},
          {10, NULL},
          {12, 12},
          {14, NULL},
          {NULL, 15},
          {16, NULL},
          {18, 18},
          {20, NULL},
          {NULL, 21},
          {22, NULL},
          {24, 24},
          {26, NULL},
          {NULL, 27},
          {28, NULL},
          {30, 30},
        });
  }

  @Test
  void testOf() {
    final int NULL = -2222;

    compareOrderedPairIterator(
        OrderedPairIterator.of(
            Arrays.asList(1, 2, 3, 5).iterator(), Arrays.asList(1, 3, 5, 7, 9).iterator()),
        new int[][] {{1, 1}, {2, NULL}, {3, 3}, {5, 5}, {NULL, 7}, {NULL, 9}});
  }

  @Test
  @SuppressWarnings("PMD.AvoidThrowingNullPointerException") // simulates a buggy comparator
  void testComparatorNullPointerException() {
    NullPointerException npe = new NullPointerException("from the comparator");
    Comparator<Integer> buggyComparator =
        (unused1, unused2) -> {
          throw npe;
        };
    OrderedPairIterator<Integer> opi =
        new OrderedPairIterator<>(
            Arrays.asList(1).iterator(), Arrays.asList(1).iterator(), buggyComparator);
    assertSame(npe, assertThrows(NullPointerException.class, opi::next));
  }

  /** An element whose {@code compareTo} method always throws the same NullPointerException. */
  @SuppressWarnings({
    "PMD.AvoidThrowingNullPointerException", // simulates a buggy compareTo
    "PMD.OverrideBothEqualsAndHashCodeOnComparable", // never compared for equality
  })
  private static final class BuggyComparable implements Comparable<BuggyComparable> {

    /** The exception that {@link #compareTo} throws. */
    static final NullPointerException NPE = new NullPointerException("from compareTo");

    /** Creates a BuggyComparable. */
    BuggyComparable() {}

    @Override
    public int compareTo(@GuardSatisfied BuggyComparable this, BuggyComparable other) {
      throw NPE;
    }
  }

  @Test
  void testCompareToNullPointerException() {
    OrderedPairIterator<BuggyComparable> opi =
        new OrderedPairIterator<>(
            Arrays.asList(new BuggyComparable()).iterator(),
            Arrays.asList(new BuggyComparable()).iterator());
    assertSame(BuggyComparable.NPE, assertThrows(NullPointerException.class, opi::next));
  }

  @Test
  void testSupertypeComparator() {
    Comparator<CharSequence> byLength = (cs1, cs2) -> Integer.compare(cs1.length(), cs2.length());
    OrderedPairIterator<String> opi =
        new OrderedPairIterator<>(
            Arrays.asList("a", "bb").iterator(), Arrays.asList("cc").iterator(), byLength);
    assertEquals(IPair.of("a", null), opi.next());
    assertEquals(IPair.of("bb", "cc"), opi.next());
    assertFalse(opi.hasNext());
  }

  @Test
  @SuppressWarnings("nullness:type.arguments.not.inferred") // tests a forbidden null element
  void testNullElement() {
    OrderedPairIterator<Integer> opi =
        new OrderedPairIterator<>(
            Arrays.<@Nullable Integer>asList(1, null, 3).iterator(),
            Arrays.asList(1, 2, 3).iterator());
    assertEquals(IPair.of(1, 1), opi.next());
    assertEquals(
        "OrderedPairIterator: the first input iterator yielded null",
        assertThrows(NullPointerException.class, opi::hasNext).getMessage());
    assertEquals(
        "OrderedPairIterator: the first input iterator yielded null",
        assertThrows(NullPointerException.class, opi::next).getMessage());
    // The iterator neither skips the null element nor returns a pair again.
    assertThrows(NullPointerException.class, opi::hasNext);
    assertThrows(NullPointerException.class, opi::next);
  }

  @Test
  @SuppressWarnings("nullness:type.arguments.not.inferred") // tests a forbidden null element
  void testNullFirstElement() {
    OrderedPairIterator<Integer> opi =
        new OrderedPairIterator<>(
            Arrays.asList(1).iterator(), Arrays.<@Nullable Integer>asList(null, 1).iterator());
    assertEquals(
        "OrderedPairIterator: the second input iterator yielded null",
        assertThrows(NullPointerException.class, opi::hasNext).getMessage());
    assertEquals(
        "OrderedPairIterator: the second input iterator yielded null",
        assertThrows(NullPointerException.class, opi::next).getMessage());
  }

  @Test
  @SuppressWarnings("nullness:type.arguments.not.inferred") // tests a forbidden null element
  void testNullElementInBothInputs() {
    OrderedPairIterator<Integer> opi =
        new OrderedPairIterator<>(
            Arrays.<@Nullable Integer>asList((Integer) null).iterator(),
            Arrays.<@Nullable Integer>asList((Integer) null).iterator());
    assertEquals(
        "OrderedPairIterator: both input iterators yielded null",
        assertThrows(NullPointerException.class, opi::next).getMessage());
  }

  /**
   * Throws an assertion unless the paired iterator contains the same values as the argument array.
   * Requires that size of opi = ints.length.
   *
   * @param opi an iterator over pairs of integers
   * @param ints an array of two-element arrays of integers
   * @throws AssertionError unless the iterator returns the same values as the argument array
   *     contains
   */
  @SuppressWarnings({
    "index:array.access.unsafe.high", // same length iterator and array, and while loop with ++ on
    // index
    "PMD.UnconditionalIfStatement", // for debugging
  })
  public static void compareOrderedPairIterator(
      OrderedPairIterator<Integer> opi, int[] @ArrayLen(2) [] ints) {
    int pairno = 0;
    while (opi.hasNext()) {
      IPair<@Nullable Integer, @Nullable Integer> pair = opi.next();
      if (false) {
        System.out.printf(
            "Iterator: <%s,%s>, array: <%s,%s>%n",
            pair.first, pair.second, ints[pairno][0], ints[pairno][1]);
      }
      assertTrue((pair.first == null) || (pair.first == ints[pairno][0]));
      assertTrue((pair.second == null) || (pair.second == ints[pairno][1]));
      pairno++;
    }
    assertEquals(ints.length, pairno);
  }
}
