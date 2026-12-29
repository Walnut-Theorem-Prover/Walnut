package Main.Commands;

import Automata.Automaton;
import Automata.AutomatonDFA;
import Automata.AutomatonLogicalOps;
import Automata.AutomatonQuantification;
import Automata.NumberSystem;
import Automata.WordAutomaton;
import Main.EvalComputations.Expressions.AlphabetLetterExpression;
import Main.EvalComputations.Expressions.AutomatonExpression;
import Main.EvalComputations.Expressions.Expression;
import Main.EvalComputations.Expressions.WordExpression;
import Main.Session;
import Main.TestCase;
import Main.UtilityMethods;
import Main.WalnutException;
import it.unimi.dsi.fastutil.ints.IntList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/** Defines a word automaton whose inputs are the free variables of the expression. */
public final class DefWord {
  private DefWord() {}

  public static TestCase defWordCommand(String name, String expression) {
    Expression result = asOutput(EvalDef.evaluateWord(expression));
    if (!(result instanceof WordExpression w)) {
      throw new WalnutException("defword requires a word or predicate with at least one free variable.");
    }

    Automaton word = w.wordAutomaton;
    boolean constrained = !w.M.fa.isTRUE_FALSE_AUTOMATON() || !w.M.fa.isTRUE_AUTOMATON();
    if (constrained || !word.fa.isDeterministicAndTotal()) {
      // combine assigns 0 to uncovered inputs. Check coverage first, since 0 may
      // itself be a valid output. Walnut's negation excludes invalid representations.
      AutomatonDFA domain = domain(w);
      AutomatonQuantification.quantify(domain, w.identifiersToQuantify);
      if (domain.getArity() == 0) {
        throw new WalnutException("defword requires at least one free variable.");
      }
      if (!AutomatonLogicalOps.not(domain).fa.isLanguageEmpty()) {
        throw new WalnutException("defword expression is undefined for some inputs.");
      }
    }

    if (constrained) {
      // W[f(n)] is stored as W[x] with the constraint x=f(n). Quantification is
      // Boolean, so project each output separately and recombine the resulting DFAs.
      IntList outputs = UtilityMethods.removeDuplicates(word.fa.getO());
      LinkedList<Automaton> parts = new LinkedList<>();
      // Build one copy at a time, since the projected DFAs can be much smaller.
      for (int output : outputs) {
        Automaton part = WordAutomaton.uncombine(word, output);
        part = AutomatonLogicalOps.and(part, w.M);
        AutomatonQuantification.quantify(part, w.identifiersToQuantify);
        parts.add(part);
      }
      Automaton first = parts.remove();
      word = AutomatonLogicalOps.combine(first, parts, outputs);
      word.setLabel(first.getLabel());
    }

    // combine canonizes using temporary labels. Rebind so the writer sorts the real inputs.
    word.bind(word.getLabel());
    word.writeAutomata(expression, Session.getWriteAddressForWordsLibrary(), name, true);
    return new TestCase(word);
  }

  /** Keep all input tracks so projection uses the same zero padding as the output DFAs. */
  private static AutomatonDFA domain(WordExpression w) {
    Automaton defined = w.wordAutomaton.clone();
    Collections.fill(defined.fa.getO(), 1);
    return AutomatonLogicalOps.and(defined, w.M);
  }

  /** Only arithmetic operands and the final result interpret a predicate as its indicator. */
  private static Expression asOutput(Expression operand) {
    if (!(operand instanceof AutomatonExpression)) return operand;
    Automaton predicate = operand.M;
    if (predicate.fa.isTRUE_FALSE_AUTOMATON()) {
      int value = predicate.fa.isTRUE_AUTOMATON() ? 1 : 0;
      return new AlphabetLetterExpression("@" + value, value);
    }
    // The evaluator owns this operand. Missing transitions mean false, so they
    // must lead to output 0 before a product with another word is taken.
    for (int q = 0; q < predicate.fa.getQ(); q++) {
      predicate.fa.setOutputIfEqual(q, predicate.fa.isAccepting(q));
    }
    predicate.fa.totalize();
    return new WordExpression(operand.toString(), predicate, new Automaton(true), new ArrayList<>());
  }

  /** Prepare just the current operator's arguments in place on the evaluation stack. */
  static void prepareOperands(List<Expression> operands) {
    Map<String, String> bases = new HashMap<>();
    for (int i = 0; i < operands.size(); i++) {
      Expression operand = asOutput(operands.get(i));
      operands.set(i, operand);
      if (!(operand instanceof WordExpression w)) continue;
      // Products match digit alphabets. Equal alphabets can still encode different
      // numbers, e.g. binary and Fibonacci representations of the same variable.
      for (Automaton a : List.of(w.wordAutomaton, w.M)) {
        for (int j = 0; j < a.getArity(); j++) {
          NumberSystem ns = a.getNS().get(j);
          if (ns == null) continue;
          String label = a.getLabel().get(j);
          String previous = bases.putIfAbsent(label, ns.getName());
          if (previous != null && !previous.equals(ns.getName())) {
            throw new WalnutException("Variable " + label + " uses incompatible number systems.");
          }
        }
      }
      // Word arithmetic minimizes by recombining outputs, which fills gaps with 0.
      // Retain the original domain alongside the constraints on the indices.
      if (!w.wordAutomaton.fa.isDeterministicAndTotal()) w.M = domain(w);
    }
  }
}
