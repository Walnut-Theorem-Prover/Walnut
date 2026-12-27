package Automata;

import Main.Prover;
import it.unimi.dsi.fastutil.ints.IntList;
import net.automatalib.word.Word;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StoredProjectionTest {
  @Test
  void projectingNonAdjacentTracksMergesDestinationsForMixedAlphabets() {
    Prover.mainProver = new Prover();
    Automaton a = new Automaton();
    var digits = List.of(List.of(1, 0), List.of(-2, 9, 1), List.of(3, 1, 0, 2), List.of(4, -5));
    a.richAlphabet.getA().addAll(digits);
    a.getNS().addAll(Collections.nCopies(4, null));
    a.determineAlphabetSize();
    a.bind(List.of("u", "x", "v", "y"));
    a.fa.initBasicFA(IntList.of(0, 1, 0));
    int first = a.richAlphabet.encode(List.of(0, 9, 2, -5));
    int second = a.richAlphabet.encode(List.of(1, 9, 0, -5));
    int last = a.richAlphabet.encode(List.of(1, 1, 3, 4));
    a.fa.getT().setNfaDTransition(0, first, IntList.of(1));
    a.fa.getT().setNfaDTransition(0, second, IntList.of(2));
    a.fa.getT().setNfaDTransition(2, last, IntList.of(1));

    AutomatonQuantification.quantify(a, List.of("v", "u"));
    assertEquals(List.of("x", "y"), a.getLabel());
    assertEquals(List.of(digits.get(1), digits.get(3)), a.richAlphabet.getA());
    assertEquals(6, a.getAlphabetSize());
    var dfa = a.fa.FAtoCompactDFA();
    for (int x = 0; x < 6; x++) {
      assertEquals(x == 4, dfa.accepts(Word.fromSymbols(x)));
      for (int y = 0; y < 6; y++) {
        assertEquals(x == 4 && y == 2, dfa.accepts(Word.fromSymbols(x, y)));
      }
    }
  }
}
