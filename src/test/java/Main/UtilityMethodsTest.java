package Main;

import it.unimi.dsi.fastutil.ints.IntList;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static Main.UtilityMethods.NO_COMMON_ROOT;

public class UtilityMethodsTest {
  @Test
  void testRemoveDuplicates() {
    // L = [1,3,2,1,3] the result is [1,3,2]
    List<Integer> L = new ArrayList<>(List.of(1,3,2,1,3));
    Assertions.assertEquals(List.of(1,3,2), UtilityMethods.removeDuplicates(L));
    Assertions.assertEquals(List.of(1,3,2,1,3), L);
    IntList outputs = IntList.of(-3, 0, -3, 1024, 0);
    Assertions.assertEquals(IntList.of(-3, 0, 1024), UtilityMethods.removeDuplicates(outputs));
    for (List<Integer> input : List.of(List.<Integer>of(), List.of(1), List.of(3, 1))) {
      IntList result = UtilityMethods.removeDuplicates(input);
      Assertions.assertEquals(input, result);
      Assertions.assertNotSame(input, result);
    }
  }

  @Test
  void testUnusedInt() {
    Assertions.assertEquals(0, UtilityMethods.unusedInt(List.of()));
    Assertions.assertEquals(-1, UtilityMethods.unusedInt(List.of(1, 0, 1)));
    Assertions.assertEquals(4, UtilityMethods.unusedInt(List.of(5, 9)));
    int min = Integer.MIN_VALUE, max = Integer.MAX_VALUE;
    Assertions.assertEquals(min, UtilityMethods.unusedInt(List.of(min + 1, max)));
    Assertions.assertEquals(max, UtilityMethods.unusedInt(List.of(0, min)));
    Assertions.assertEquals(max - 2, UtilityMethods.unusedInt(List.of(min, max, max - 1, max - 3)));
  }

  @Test
  void testCommonRoot() {
    Assertions.assertEquals(2, UtilityMethods.commonRoot(4, 2));
    Assertions.assertEquals(NO_COMMON_ROOT, UtilityMethods.commonRoot(1, 2));
    Assertions.assertEquals(NO_COMMON_ROOT, UtilityMethods.commonRoot(2, 3));
    Assertions.assertEquals(NO_COMMON_ROOT, UtilityMethods.commonRoot(6, 10));
    Assertions.assertEquals(4, UtilityMethods.commonRoot(4, 16));
    Assertions.assertEquals(NO_COMMON_ROOT, UtilityMethods.commonRoot(12, 24));
    Assertions.assertEquals(3, UtilityMethods.commonRoot(27, 81));
  }

  @Test
  void testIsSorted() {
    Assertions.assertTrue(UtilityMethods.isSorted(List.of("1")));
    Assertions.assertTrue(UtilityMethods.isSorted(List.of("1","2","3")));
    Assertions.assertFalse(UtilityMethods.isSorted(List.of("1","3","2")));
    Assertions.assertFalse(UtilityMethods.isSorted(List.of("3","2","1")));
  }

  @Test
  void testDetermineExponentAvoidsRoundingError() {
    // 243 = 3^5. A logarithm-based calculation previously returned 4 due to round-off.
    Assertions.assertEquals(5, UtilityMethods.determineExponent(243, 3));
  }
}
