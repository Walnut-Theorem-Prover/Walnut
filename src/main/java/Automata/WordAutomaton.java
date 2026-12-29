package Automata;

import Automata.FA.ProductStrategies;
import Main.EvalComputations.Token.ArithmeticOperator;
import Main.EvalComputations.Token.LogicalOperator;
import Main.EvalComputations.Token.RelationalOperator;
import Main.Logging;
import Main.UtilityMethods;
import Main.WalnutException;
import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;

import java.util.*;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

import static Main.Logging.*;

/**
 * This class handles various DFAO operations.
 * Eventually this should be strong-typed.
 */
public class WordAutomaton {
  /**
   * Build R(wordA[n], x) as the union of (wordA[n] = o) AND R(o, x).
   * One equality test covers every state emitting o. Undefined inputs satisfy no branch.
   */
  public static AutomatonDFA outputRelation(Automaton wordA, IntFunction<Automaton> relation) {
      AutomatonDFA result = new AutomatonDFA(false);
      for (int output : UtilityMethods.removeDuplicates(wordA.fa.getO())) {
          Automaton part = wordA.clone();
          compareWordAutomaton(part, output, RelationalOperator.Ops.EQUAL);
          part = AutomatonLogicalOps.and(part, relation.apply(output));
          result = AutomatonLogicalOps.or(result, part, LogicalOperator.OR);
      }
      return result;
  }

  /**
   * The operator can be one of "<" ">" "=" "!=" "<=" ">=".
   * For example if operator = "<" then this method changes the word A
   * to a DFA that accepts x iff this[x] < o lexicographically.
   * To be used only when A is a DFAO (word).
   */
  public static void compareWordAutomaton(Automaton wordA, int o, RelationalOperator.Ops operator) {
      String opStr = operator.getSymbol();
      long timeBefore = System.currentTimeMillis();
      logMessage(COMPARING + " (" + opStr + ") against " + o + ":" + wordA.fa.getQ() + " states");
      Logging.indent();
      if (operator == RelationalOperator.Ops.EQUAL) {
          wordA.fa.setOutputIfEqual(o);
      } else {
          IntList wordAOutput = wordA.getFa().getO();
          for (int p = 0; p < wordA.fa.getQ(); p++) {
              wordA.fa.setOutputIfEqual(p, RelationalOperator.compare(operator, wordAOutput.getInt(p), o));
          }
      }
      // As of now, this is *not* a word automaton
      wordA.determinizeAndMinimize();
      long timeAfter = System.currentTimeMillis();
      Logging.dedent();
      logMessage(COMPARED + " (" + opStr + ") against " + o + ":" + wordA.fa.getQ() + " states - " + (timeAfter - timeBefore) + "ms");
  }

    /**
     * The operator can be one of "<" ">" "=" "!=" "<=" ">=".
     * For example if operator = "<" then this method returns
     * a DFA that accepts x iff this[x] < W[x] lexicographically.
     * To be used only when A and B are DFAOs (words).
     */
    public static Automaton compareWordAutomata(Automaton wordA, Automaton wordB, String operator) {
        long timeBefore = System.currentTimeMillis();
        logMessage(COMPARING + " (" + operator + "):"
                + wordA.fa.getQ() + " states - "+ wordB.fa.getQ() + " states");
        Logging.indent();
        Automaton M = ProductStrategies.crossProductAndMinimize(wordA, wordB, operator);
        Logging.dedent();
        long timeAfter = System.currentTimeMillis();
        logMessage(COMPARED + " (" + operator + "):"
                + M.fa.getQ() + " states - " + (timeAfter - timeBefore) + "ms");
        return M;
    }

    /**
     * The operator can be one of "+" "-" "/" "*".
     * For example if operator = "+" then this method returns
     * a DFAO that outputs o+this[x] (or this[x]+p) on input x.
     * To be used only when this automaton and M are DFAOs (words).
     */
    public static void applyWordArithOperator(Automaton wordA, int o, ArithmeticOperator.Ops op, boolean reverse) {
        String opStr = op.getSymbol();
        long timeBefore = System.currentTimeMillis();
        logMessage(APPLYING + " operator (" + opStr + "):" + wordA.fa.getQ() + " states");
        Logging.indent();
        for (int p = 0; p < wordA.fa.getQ(); p++) {
            IntList thisO = wordA.fa.getO();
            int thisP = thisO.getInt(p);
            thisO.set(p,
                reverse ? ArithmeticOperator.arith(op, thisP, o) : ArithmeticOperator.arith(op, o, thisP));
        }
        minimizeSelfWithOutput(wordA);
        long timeAfter = System.currentTimeMillis();
        Logging.dedent();
        logMessage(APPLIED + " operator (" + opStr + "):" + wordA.fa.getQ() + " states - " + (timeAfter - timeBefore) + "ms");
    }

    /**
     * The operator can be one of "+" "-" "*" "/".
     * For example if operator = "+" then this method returns a DFAO that outputs this[x] + B[x] on input x.
     * To be used only when this A and M are DFAOs (words).
     */
    public static Automaton applyWordOperator(Automaton wordA, Automaton wordB, String operator) {
        long timeBefore = System.currentTimeMillis();
        logMessage(APPLYING + " operator (" + operator + "):"
            + wordA.fa.getQ() + " states - " + wordB.fa.getQ() + " states");
        Logging.indent();
        Automaton N = ProductStrategies.crossProduct(wordA, wordB, operator);
        N = minimizeWithOutput(N);
        long timeAfter = System.currentTimeMillis();
        Logging.dedent();
        logMessage(APPLIED + " operator (" + operator + "):"
            + N.fa.getQ() + " states - " + (timeAfter - timeBefore) + "ms");
        return N;
    }

  /**
   * Reverse a DFAO. Use Theorem 4.3.3 from Allouche & Shallit.
   * The returned object is deterministic.
   */
  public static void reverseWithOutput(Automaton wordA, boolean reverseMsd) {
      if (wordA.fa.isTRUE_FALSE_AUTOMATON()) {
          return;
      }

      long timeBefore = System.currentTimeMillis();
      logMessage(REVERSING + ": " + wordA.fa.getQ() + " states");
      Logging.indent();
      // After reversing, all states with this output will be removed.
      OptionalInt deadOutput = wordA.fa.addDistinguishedDeadState();

      // need to define states, an initial state, transitions, and outputs.
      Map<Integer, Integer> newInitState = new HashMap<>();
      for (int i = 0; i < wordA.fa.getQ(); i++) {
          newInitState.put(i, wordA.fa.getO().getInt(i));
      }

      IntList newO = new IntArrayList();
      List<Int2ObjectRBTreeMap<IntList>> newD = new ArrayList<>();

      List<Map<Integer, Integer>> newStates = new ArrayList<>();
      newStates.add(newInitState);

      Map<Map<Integer, Integer>, Integer> newStatesHash = new HashMap<>();
      newStatesHash.put(newInitState, newStates.size() - 1);

      Queue<Map<Integer, Integer>> newStatesQueue = new LinkedList<>();
      newStatesQueue.add(newInitState);

      while (!newStatesQueue.isEmpty()) {
          Map<Integer, Integer> currState = newStatesQueue.remove();

          // set up the output of this state to be g(q0), where g = currState.
          newO.add((int) currState.get(wordA.fa.getQ0()));

          newD.add(new Int2ObjectRBTreeMap<>());

          if (wordA.fa.getT().getNfaStateKeySet(wordA.fa.getQ0()).size() != wordA.getAlphabetSize()) {
              throw new WalnutException("Automaton should be deterministic!");
          }
          for (int l : wordA.fa.getT().getNfaStateKeySet(wordA.fa.getQ0())) {
              Map<Integer, Integer> toState = new HashMap<>();

              for (int i = 0; i < wordA.fa.getQ(); i++) {
                  toState.put(i, currState.get(wordA.fa.getT().getNfaStateDests(i, l).getInt(0)));
              }

              if (!newStatesHash.containsKey(toState)) {
                  newStates.add(toState);
                  newStatesQueue.add(toState);
                  newStatesHash.put(toState, newStates.size() - 1);
              }

              // set up the transition.
              IntList newList = new IntArrayList();
              newList.add((int) newStatesHash.get(toState));
              newD.get(newD.size() - 1).put(l, newList);
          }
      }

      wordA.fa.setFields(newStates.size(), newO, newD);
      wordA.fa.setQ0(0); // The initial function-state was inserted first.

      if (reverseMsd) {
          NumberSystem.flipNS(wordA.getNS());
      }

      minimizeSelfWithOutput(wordA);

      if (deadOutput.isPresent()) {
          // note: wordA is deterministic
          AutomatonLogicalOps.removeStatesWithOutputRebuild(wordA.fa, deadOutput.getAsInt());
          wordA.forceCanonize();
      }

      long timeAfter = System.currentTimeMillis();
      Logging.dedent();
      logMessage(REVERSED + ": " + wordA.fa.getQ() + " states - " + (timeAfter - timeBefore) + "ms");
  }

  /**
   * Return a copy accepting precisely the inputs on which wordA has this output.
   * Callers projecting one output at a time can avoid holding all the copies at once.
   */
  public static Automaton uncombine(Automaton wordA, int output) {
      Automaton M = wordA.clone();
      M.fa.setOutputIfEqual(output);
      return M;
  }

  /**
   * @param outputs A list of integers, indicating which uncombined automata and in what order to return.
   * @return A list of non-word automata, each corresponding to the list of outputs.
   * For the sake of an example, suppose that outputs is [0,1,2], then we return the list of automaton without output
   * which accepts if the output in our automaton is 0,1 or 2 respectively.
   */
  public static List<Automaton> uncombine(Automaton wordA, List<Integer> outputs) {
      List<Automaton> automata = new ArrayList<>(outputs.size());
      for (Integer output : outputs) {
          automata.add(uncombine(wordA, output));
      }
      return automata;
  }

  /**
   * Transform the language of each distinct output and recombine using the original values.
   * The operation receives a fresh copy and may modify it or return a replacement.
   * All transformed automata must have the same input tracks in the same order.
   */
  public static Automaton transformOutputs(Automaton wordA, UnaryOperator<Automaton> transform) {
      IntList outputs = UtilityMethods.removeDuplicates(wordA.fa.getO());
      Queue<Automaton> parts = new ArrayDeque<>(outputs.size());
      // Transform each copy immediately, since the result can be much smaller.
      for (int output : outputs) {
          parts.add(transform.apply(uncombine(wordA, output)));
      }
      Automaton first = parts.remove();
      Automaton result = AutomatonLogicalOps.combine(first, parts, outputs);
      // combine uses temporary labels. Projection may have changed the original inputs.
      result.setLabel(first.getLabel());
      return result;
  }

  /**
   * Minimize a DFAO by minimizing the language of each output separately.
   * Inputs with no output stay that way.
   */
  public static Automaton minimizeWithOutput(Automaton wordA) {
      OptionalInt deadOutput = OptionalInt.empty();
      if (!wordA.fa.isDeterministicAndTotal()) {
          // A missing transition means the word is undefined there. transformOutputs() would give those
          // inputs output 0, as if the word had that value. Send them to a state with an unused output
          // instead, so that they can be told apart from real outputs below.
          wordA = wordA.clone();
          deadOutput = wordA.fa.addDistinguishedDeadState();
      }
      Automaton result = transformOutputs(wordA, part -> {
          part.determinizeAndMinimize();
          return part;
      });
      if (deadOutput.isPresent()) {
          // The unused output is not a real value of the word. Remove the transitions to its state, so that
          // those inputs are undefined again.
          AutomatonLogicalOps.removeStatesWithOutputRebuild(result.fa, deadOutput.getAsInt());
          result.forceCanonize();
      }
      return result;
  }

  public static void minimizeSelfWithOutput(Automaton wordA) {
      Automaton N = minimizeWithOutput(wordA);
      wordA.copy(N);
  }
}
