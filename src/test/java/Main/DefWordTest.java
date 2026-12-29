package Main;

import Automata.Automaton;
import Main.Commands.EvalDef;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

class DefWordTest {
  private final Prover prover = new Prover();

  @BeforeEach
  void setUp(@TempDir Path session) {
    Session.setPathsAndNames(session + "/", Session.getAddressForIntegrationTestResults() + "Global/", false);
  }

  @Test
  void indexedFibonacciWord() throws IOException {
    prover.dispatch("defword G \"F[2*n+5]\";");
    assertPredicate("?msd_fib An G[n]=F[2*n+5]");
    prover.dispatch("defword H \"?msd_fib G[n+1]\";");
    assertPredicate("?msd_fib An H[n]=F[2*n+7]");
  }

  @Test
  void explicitBaseOverridesInferenceOnlyInItsScope() {
    Predicate scoped = Predicate.forDefWord("(?msd_2 (F[i+1])) + F[j+1]");
    Predicate explicit = new Predicate("(?msd_2 (F[i+1])) + (?msd_fib F[j+1])");
    Assertions.assertEquals(explicit.toString(), scoped.toString());
  }

  @Test
  void wordArithmetic() throws IOException {
    for (String expression : List.of("T[n]+RS[n]", "2*T[n]+3", "T[2*n+3]+RS[3*n+4]", "T[n+1]-2")) {
      prover.dispatch("defword X \"" + expression + "\";");
      assertPredicate("An X[n]=" + expression);
    }
  }

  @Test
  void freeVariablesAreSorted() throws IOException {
    prover.dispatch("defword X \"2*T[j]+T[i]\";");
    assertPredicate("Ai,j X[i][j]=2*T[j]+T[i]");
    prover.dispatch("defword Y \"X[j+1][i+2]\";");
    assertPredicate("Ai,j Y[i][j]=2*T[i+2]+T[j+1]");
  }

  @Test
  void missingPredicateTransitionsMeanZero() throws IOException {
    prover.dispatch("def zero \"n=0\";");
    prover.dispatch("defword Z \"$zero(n)\";");
    assertPredicate("An (n=0 & Z[n]=1) | (n>0 & Z[n]=0)");
    prover.dispatch("defword X \"(n=0)*7+T[n]*(~(n=0))\";");
    assertPredicate("An (n=0 & X[n]=7) | (n>0 & X[n]=T[n])");
  }

  @Test
  void predicateArithmetic() throws IOException {
    prover.dispatch("def even \"E k n=2*k\";");
    prover.dispatch("defword X \"$even(n)*T[n]+(~$even(n))*RS[n]\";");
    assertPredicate("An $even(n) => X[n]=T[n]");
    assertPredicate("An ~$even(n) => X[n]=RS[n]");
    prover.dispatch("defword Y \"(1=1)*X[n]+(1=0)\";");
    assertPredicate("An Y[n]=X[n]");
  }

  @Test
  void multilineCaseExpression() throws IOException {
    prover.dispatch("load defword_examples.txt;");
    assertPredicate("An $defwordEven(n) => defwordThreeWayChoice[n]=T[n]");
    assertPredicate("An (~$defwordEven(n)&$defwordMultipleOfThree(n)) => defwordThreeWayChoice[n]=RS[n]");
    assertPredicate("An (~$defwordEven(n)&~$defwordMultipleOfThree(n)) => defwordThreeWayChoice[n]=PD[n]");
  }

  @Test
  void undefinedResultsDoNotReplaceAnExistingWord() throws IOException {
    prover.dispatch("defword X \"T[n]\";");
    for (String expression : List.of("T[n-1]", "partial_word[n]", "2*partial_word[n]+1", "0*T[n-1]")) {
      WalnutException error = Assertions.assertThrows(WalnutException.class,
          () -> prover.dispatch("defword X \"" + expression + "\";"));
      Assertions.assertTrue(error.getMessage().contains("undefined"), error.getMessage());
    }
    assertPredicate("An X[n]=T[n]");
    // The fixture is defined at 1, so this use of a partial word is safe.
    prover.dispatch("defword Y \"T[n]+partial_word[1]\";");
    assertPredicate("An Y[n]=T[n]+9");
  }

  @Test
  void incompatibleNumberSystems() {
    for (String expression : List.of("T[n]+F[n]", "T[n+1]+F[n+1]", "T[i+1]+PR[j]")) {
      Assertions.assertThrows(WalnutException.class, () -> prover.dispatch("defword X \"" + expression + "\";"));
    }
  }

  @Test
  void requiresAnIndexedWordOrPredicate() {
    for (String expression : List.of("n+1", "42", "T[1]", "An n=n")) {
      Assertions.assertThrows(WalnutException.class, () -> prover.dispatch("defword X \"" + expression + "\";"));
    }
  }

  @Test
  void predicateArithmeticIsLocalToDefword() {
    for (String command : List.of("eval", "def")) {
      Assertions.assertThrows(WalnutException.class,
          () -> prover.dispatch(command + " \"An (n=0)*T[n]=0\";"));
    }
  }

  private static void assertPredicate(String predicate) {
    Automaton result = EvalDef.evaluatePredicate(predicate);
    Assertions.assertTrue(result.fa.isTRUE_FALSE_AUTOMATON() && result.fa.isTRUE_AUTOMATON(), predicate);
  }
}
