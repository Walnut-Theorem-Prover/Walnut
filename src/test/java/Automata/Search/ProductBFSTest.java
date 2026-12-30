package Automata.Search;

import net.automatalib.alphabet.impl.Alphabets;
import net.automatalib.automaton.fsa.impl.CompactDFA;
import net.automatalib.word.Word;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProductBFSTest {
  @Test
  void returnsTheShortestWitnessAndHandlesEmptySearches() {
    assertEquals(Word.fromSymbols(1), ProductBFS.shortestWitnessWordInt(
        new int[]{0}, 2,
        (state, symbol, out) -> {
          out[0] = symbol == 1 ? 2 : 1;
          return true;
        }, state -> state[0] == 2));

    assertEquals(Word.epsilon(), ProductBFS.shortestWitnessWordInt(
        new int[]{0}, 1, (state, symbol, out) -> {
          fail("An accepting start does not need a transition");
          return false;
        }, state -> true));

    assertNull(ProductBFS.shortestWitnessWordInt(
        new int[]{0}, 1,
        (state, symbol, out) -> {
          out[0] = (state[0] + 1) % 3;
          return true;
        }, state -> false));
  }

  @Test
  void projectionsMayRepeatSymbolsAndOmitLocalAlphabetSymbols() {
    var left = new CompactDFA<Integer>(Alphabets.integers(0, 4));
    var right = new CompactDFA<Integer>(Alphabets.integers(0, 2));
    left.addInitialState(false);
    left.addState(true);
    right.addInitialState(false);
    right.addState(true);
    for (int symbol = 0; symbol < 5; symbol++) {
      left.setTransition(0, symbol, symbol == 4 ? 1 : 0);
      left.setTransition(1, symbol, 1);
    }
    for (int symbol = 0; symbol < 3; symbol++) {
      right.setTransition(0, symbol, symbol == 2 ? 1 : 0);
      right.setTransition(1, symbol, 1);
    }
    @SuppressWarnings("unchecked")
    CompactDFA<Integer>[] components = new CompactDFA[]{left, right};

    assertEquals(Word.fromSymbols(3), ProductBFS.shortestWitnessWordProduct(
        new int[]{0, 0}, 4, components,
        new int[][]{{4, 0}, {4, 0}, {1, 2}, {4, 2}}, new boolean[]{true, true}));
    assertNull(ProductBFS.shortestWitnessWordProduct(
        new int[]{0, 0}, 2, components,
        new int[][]{{1, 2}, {1, 2}}, new boolean[]{true, true}));
  }

  @Test
  void anUndefinedProjectedTransitionCanWitnessRejection() {
    var dfa = new CompactDFA<Integer>(Alphabets.integers(0, 2));
    dfa.addInitialState(true);
    dfa.setTransition(0, 1, 0);
    @SuppressWarnings("unchecked")
    CompactDFA<Integer>[] components = new CompactDFA[]{dfa};

    assertEquals(Word.fromSymbols(2), ProductBFS.shortestWitnessWordProduct(
        new int[]{0}, 3, components, new int[][]{{1}, {1}, {0}}, new boolean[]{false}));
  }
}
