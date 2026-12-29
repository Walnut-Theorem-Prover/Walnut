package Main;

import Automata.Automaton;
import Automata.NumberSystem;
import Automata.WordAutomaton;
import Main.Commands.EvalDef;
import Main.EvalComputations.Expressions.Expression;
import Main.EvalComputations.Expressions.VariableExpression;
import Main.EvalComputations.Expressions.WordExpression;
import Main.EvalComputations.Token.ArithmeticOperator;
import Main.EvalComputations.Token.RelationalOperator;
import Main.EvalComputations.Token.Token;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import static org.junit.jupiter.api.Assertions.*;

class WordOutputTest {
  @Test
  void mixedOperatorsBuildOneRelationPerOutput() {
    Session.setPathsAndNamesIntegrationTests();
    // Count the actual number-system operations, independent of timings and logging.
    List<Integer> outputs = new ArrayList<>();
    NumberSystem ns = new NumberSystem("msd_2") {
      @Override
      public Automaton comparison(int a, String b, RelationalOperator.Ops op) {
        outputs.add(a);
        return super.comparison(a, b, op);
      }

      @Override
      public Automaton arithmetic(int a, String b, String c, ArithmeticOperator.Ops op) {
        outputs.add(a);
        return super.arithmetic(a, b, c, op);
      }
    };
    Automaton rs = new Automaton(Session.getReadFileForWordsLibrary("RS.txt"));
    rs.bind(List.of("n"));
    for (Token op : List.of(new RelationalOperator(0, "=", ns), new ArithmeticOperator(0, "+", ns))) {
      outputs.clear();
      Stack<Expression> stack = new Stack<>();
      stack.push(new WordExpression("RS[n]", rs, new Automaton(true), List.of()));
      stack.push(new VariableExpression("x"));
      op.act(stack);
      assertEquals(List.of(0, 1), outputs, op.toString());
      assertEquals(List.of(0, 0, 1, 1), rs.fa.getO());
    }
  }

  @Test
  void transformOutputsVisitsEachValueOnceAndKeepsTransformedLabels() {
    Session.setPathsAndNamesIntegrationTests();
    Automaton rs = new Automaton(Session.getReadFileForWordsLibrary("RS.txt"));
    rs.bind(List.of("n"));
    List<List<Integer>> masks = new ArrayList<>();
    Automaton result = WordAutomaton.transformOutputs(rs, part -> {
      masks.add(List.copyOf(part.fa.getO()));
      part.bind(List.of("m"));
      return part;
    });

    assertEquals(List.of(List.of(1, 1, 0, 0), List.of(0, 0, 1, 1)), masks);
    assertEquals(List.of("n"), rs.getLabel());
    assertEquals(List.of(0, 0, 1, 1), rs.fa.getO());
    assertEquals(List.of("m"), result.getLabel());
    assertTrue(EqualityUtils.faEqual(rs.fa, result.fa));
  }

  @Test
  void repeatedOutputsPreserveOperandOrderAndIndexConstraints() {
    Session.setPathsAndNamesIntegrationTests();
    for (String predicate : List.of(
        "An,x (x<RS[n+1] <=> (x=0 & RS[n+1]=@1))",
        "An,x,y (x-RS[n+1]=y <=> ((RS[n+1]=@0 & x=y) | (RS[n+1]=@1 & x=y+1)))",
        "An,x,y (RS[n+1]*x=y <=> ((RS[n+1]=@0 & y=0) | (RS[n+1]=@1 & y=x)))")) {
      Automaton result = EvalDef.evaluatePredicate(predicate);
      assertTrue(result.fa.isTRUE_FALSE_AUTOMATON() && result.fa.isTRUE_AUTOMATON(), predicate);
    }
  }
}
