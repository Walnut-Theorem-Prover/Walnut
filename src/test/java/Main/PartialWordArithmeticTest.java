package Main;

import Automata.Automaton;
import Main.Commands.EvalDef;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;

class PartialWordArithmeticTest {
  @BeforeEach
  void setUp() {
    Session.setPathsAndNamesIntegrationTests();
  }

  @TestFactory
  List<DynamicTest> testPartialWordArithmetic() {
    List<DynamicTest> tests = new ArrayList<>();
    for (String op : List.of("+", "-", "*")) {
      for (String operand : List.of("x", "(x+1)")) {
        for (String expr : List.of("partial_word[n] " + op + " " + operand, operand + " " + op + " partial_word[n]")) {
          String expected = "(n=0 & " + expr.replace("partial_word[n]", "5") + " = y) | (n=1 & "
              + expr.replace("partial_word[n]", "9") + " = y)";
          String predicate = "?msd_neg_2 An,x,y ((" + expr + " = y) <=> (" + expected + "))";
          tests.add(DynamicTest.dynamicTest(predicate, () -> {
            Automaton result = EvalDef.evaluatePredicate(predicate);
            Assertions.assertTrue(result.fa.isTRUE_FALSE_AUTOMATON(), predicate);
            Assertions.assertTrue(result.fa.isTRUE_AUTOMATON(), predicate);
          }));
        }
      }
    }
    return tests;
  }

  @TestFactory
  List<DynamicTest> testPartialWordArithmeticWithConstantOrWord() {
    List<DynamicTest> tests = new ArrayList<>();
    for (String expr : List.of("partial_word[n] + 1", "7 - partial_word[n]", "_partial_word[n]",
        "partial_word[n] * partial_word[n]")) {
      String predicate = "?msd_neg_2 An,y ((" + expr + " = y) <=> ((n=0 & " + expr.replace("partial_word[n]", "5")
          + " = y) | (n=1 & " + expr.replace("partial_word[n]", "9") + " = y)))";
      tests.add(DynamicTest.dynamicTest(predicate, () -> {
        Automaton result = EvalDef.evaluatePredicate(predicate);
        Assertions.assertTrue(result.fa.isTRUE_FALSE_AUTOMATON(), predicate);
        Assertions.assertTrue(result.fa.isTRUE_AUTOMATON(), predicate);
      }));
    }
    return tests;
  }
}
