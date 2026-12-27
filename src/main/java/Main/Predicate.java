/*	 Copyright 2016 Hamoon Mousavi, 2025 John Nicol
 *
 * 	 This file is part of Walnut.
 *
 *   Walnut is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   Walnut is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *   GNU General Public License for more details.
 *
 *   You should have received a copy of the GNU General Public License
 *   along with Walnut.  If not, see <http://www.gnu.org/licenses/>.
 */

package Main;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import Automata.NumberSystem;
import Automata.Automaton;
import Main.EvalComputations.Token.AlphabetLetter;
import Main.EvalComputations.Token.ArithmeticOperator;
import Main.EvalComputations.Token.Function;
import Main.EvalComputations.Token.LeftParenthesis;
import Main.EvalComputations.Token.LogicalOperator;
import Main.EvalComputations.Token.NumberLiteral;
import Main.EvalComputations.Token.Operator;
import Main.EvalComputations.Token.RelationalOperator;
import Main.EvalComputations.Token.RightParenthesis;
import Main.EvalComputations.Token.Token;
import Main.EvalComputations.Token.Variable;
import Main.EvalComputations.Token.Word;

import static Automata.NumberSystem.MSD_2;
import static Automata.ParseMethods.PATTERN_WHITESPACE;
import static Main.Prover.TXT_EXTENSION;

public class Predicate {
    String predicate;
    List<Token> postOrder;
    private final Stack<Operator> operatorStack;
    public final boolean defWord;
    private final int realStartingPosition;
    private final String defaultNumberSystem;
    private final String symbolicFunction;
    private Matcher MATCHER_FOR_LOGICAL_OPERATORS;
    private Matcher MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES;
    private Matcher MATCHER_FOR_RELATIONAL_OPERATORS;
    private Matcher MATCHER_FOR_ARITHMETIC_OPERATORS;
    private Matcher MATCHER_FOR_NUMBER_SYSTEM;
    private Matcher MATCHER_FOR_WORD;
    private Matcher MATCHER_FOR_FUNCTION;
    private Matcher MATCHER_FOR_MACRO;
    private Matcher MATCHER_FOR_VARIABLE;
    private Matcher MATCHER_FOR_NUMBER_LITERAL;
    private Matcher MATCHER_FOR_ALPHABET_LETTER;
    private Matcher MATCHER_FOR_LEFT_PARENTHESIS;
    private Matcher MATCHER_FOR_RIGHT_PARENTHESIS;
    private Matcher MATCHER_FOR_WHITESPACE;

    // Alphanumeric, but not starting with reserved letters A,E,I
    private static final String ALPHANUMERIC = "([a-zA-Z&&[^AEI]]\\w*)";
    private static final String ANCHOR = "\\G";
    private static final String WHITESPACE = "\\s*";
    private static final String LEFT_PAREN = "\\(";
    private static final String RIGHT_PAREN = "\\)";
    private static final String LEFT_BRACKET = "\\[";
    private static final String RELATIONAL_OPERATORS = "(>=|<=|<|>|=|!=)"; // Relational operators
    private static final String ARITHMETIC_OPERATORS = "([_/*+\\-])"; // Arithmetic operators
    private static final String LOGICAL_OPERATORS = "(?<!\\.)(`|\\^|\\&|\\~|\\||=>|<=>|E|A|I|\\u02DC|\\u0303)";
    // Matches number systems like msd_5, lsd_fib, msd5, lsd, or standalone numbers/words like 42, fib
    private static final String NUMBER_SYSTEM =
        "\\?((" +
            "(msd|lsd)(_?(\\d+|\\w+))" + // Matches msd_5, lsd_10, msd5, or lsd_fib
            "|" + "(\\d+|\\w+)))";       // Matches standalone numbers (e.g., 42) or words (e.g., fib)


    // allow automata names that start with A, E, I, for stuff like .AUTOMATON[..] or .EVEN[..], etc.
    static Pattern PATTERN_FOR_LOGICAL_OPERATORS =
        Pattern.compile(ANCHOR + WHITESPACE + LOGICAL_OPERATORS);
    static Pattern PATTERN_FOR_LIST_OF_QUANTIFIED_VARIABLES =
        Pattern.compile(ANCHOR + WHITESPACE + "((" + WHITESPACE + ALPHANUMERIC + WHITESPACE + ")(\\s*,\\s*" + ALPHANUMERIC + WHITESPACE + ")*)");
    static Pattern PATTERN_FOR_RELATIONAL_OPERATORS = Pattern.compile(ANCHOR + WHITESPACE + RELATIONAL_OPERATORS);
    static Pattern PATTERN_FOR_ARITHMETIC_OPERATORS = Pattern.compile(ANCHOR + WHITESPACE  + ARITHMETIC_OPERATORS);

    static Pattern PATTERN_FOR_NUMBER_SYSTEM = Pattern.compile(ANCHOR + WHITESPACE + NUMBER_SYSTEM);
    private static final int R_NUMBER_SYSTEM_TOKEN = 1;

    // In ordinary predicates, the logical operator matcher gets first choice of A, E and I.
    static Pattern PATTERN_FOR_WORD = Pattern.compile(
        ANCHOR + WHITESPACE + "\\.?" + Prover.RE_WORD_OF_CMD_NO_SPC + WHITESPACE + LEFT_BRACKET);
    static Pattern PATTERN_FOR_FUNCTION = Pattern.compile(ANCHOR + WHITESPACE + "\\$" + ALPHANUMERIC + WHITESPACE + LEFT_PAREN);
    static Pattern PATTERN_FOR_MACRO = Pattern.compile(ANCHOR + "(\\s*)\\#" + ALPHANUMERIC + WHITESPACE + LEFT_PAREN);
    static Pattern PATTERN_FOR_VARIABLE = Pattern.compile(ANCHOR + WHITESPACE + ALPHANUMERIC);
    static Pattern PATTERN_FOR_NUMBER_LITERAL = Pattern.compile(ANCHOR + WHITESPACE + "(\\d+)");
    static Pattern PATTERN_FOR_ALPHABET_LETTER = Pattern.compile(ANCHOR + WHITESPACE + "@(\\s*([+\\-])?\\s*\\d+)");
    static Pattern PATTERN_FOR_LEFT_PARENTHESIS = Pattern.compile(ANCHOR + WHITESPACE + LEFT_PAREN);
    static Pattern PATTERN_FOR_RIGHT_PARENTHESIS = Pattern.compile(ANCHOR + WHITESPACE + RIGHT_PAREN);
    static Pattern PATTERN_FOR_WHITESPACE = Pattern.compile(ANCHOR + "\\s+");

    private static final Pattern PATTERN_LEFT_BRACKET = Pattern.compile(ANCHOR + WHITESPACE + LEFT_BRACKET);

    public Predicate(String predicate) {
        this(MSD_2, predicate, 0);
    }

    public static Predicate forDefWord(String expression) {
        return new Predicate(MSD_2, expression, 0, null, true);
    }

    /**
     * find(index) with an explicit reset first. Java specifies that find(int) resets the matcher, so on
     * the JVM the reset is a no-op; the browser build's regex engine keeps the previous-match state
     * across find(int) calls, which breaks the \G anchor at any position after the first match.
     */
    public static boolean matchAt(Matcher m, int index) {
        m.reset();
        return m.find(index);
    }

    private void initializeMatchers() {
        MATCHER_FOR_LOGICAL_OPERATORS = PATTERN_FOR_LOGICAL_OPERATORS.matcher(predicate);
        MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES = PATTERN_FOR_LIST_OF_QUANTIFIED_VARIABLES.matcher(predicate);
        MATCHER_FOR_RELATIONAL_OPERATORS = PATTERN_FOR_RELATIONAL_OPERATORS.matcher(predicate);
        MATCHER_FOR_ARITHMETIC_OPERATORS = PATTERN_FOR_ARITHMETIC_OPERATORS.matcher(predicate);
        MATCHER_FOR_NUMBER_SYSTEM = PATTERN_FOR_NUMBER_SYSTEM.matcher(predicate);
        MATCHER_FOR_WORD = PATTERN_FOR_WORD.matcher(predicate);
        MATCHER_FOR_FUNCTION = PATTERN_FOR_FUNCTION.matcher(predicate);
        MATCHER_FOR_MACRO = PATTERN_FOR_MACRO.matcher(predicate);
        MATCHER_FOR_VARIABLE = PATTERN_FOR_VARIABLE.matcher(predicate);
        MATCHER_FOR_NUMBER_LITERAL = PATTERN_FOR_NUMBER_LITERAL.matcher(predicate);
        MATCHER_FOR_ALPHABET_LETTER = PATTERN_FOR_ALPHABET_LETTER.matcher(predicate);
        MATCHER_FOR_LEFT_PARENTHESIS = PATTERN_FOR_LEFT_PARENTHESIS.matcher(predicate);
        MATCHER_FOR_RIGHT_PARENTHESIS = PATTERN_FOR_RIGHT_PARENTHESIS.matcher(predicate);
        MATCHER_FOR_WHITESPACE = PATTERN_FOR_WHITESPACE.matcher(predicate);
    }

    public Predicate(
        String defaultNumberSystem,
        String predicate,
        int realStartingPosition) {
        this(defaultNumberSystem, predicate, realStartingPosition, null);
    }

    public Predicate(
            String defaultNumberSystem,
            String predicate,
            int realStartingPosition,
            String symbolicFunction) {
        this(defaultNumberSystem, predicate, realStartingPosition, symbolicFunction, false);
    }

    private Predicate(String defaultNumberSystem, String predicate, int realStartingPosition,
                      String symbolicFunction, boolean defWord) {
        this.defWord = defWord;
        operatorStack = new Stack<>();
        postOrder = new ArrayList<>();
        this.realStartingPosition = realStartingPosition;
        this.predicate = predicate;
        this.defaultNumberSystem = defaultNumberSystem;
        this.symbolicFunction = symbolicFunction;
        if (PATTERN_WHITESPACE.matcher(predicate).matches()) return;
        initializeMatchers();
        tokenizeAndComputePostOrder();
    }

    private String numberSystemOrDefault(String explicitNumberSystem) {
        return explicitNumberSystem == null ? defaultNumberSystem : explicitNumberSystem;
    }

    private void tokenizeAndComputePostOrder() {
        // Save one declaration per open parenthesis. Null means no ?base is in scope,
        // even when the parser has a default number system.
        Stack<String> numberSystems = new Stack<>();
        String explicitNumberSystem = null;
        int index = 0;
        Token t;
        Operator op;
        boolean lastTokenWasOperator = true;
        while (index < predicate.length()) {
            String currentNumberSystem = numberSystemOrDefault(explicitNumberSystem);
            // In defword, A[n] is a word and A n ... is a quantifier.
            if (matchAt(MATCHER_FOR_LOGICAL_OPERATORS, index) && !(defWord && matchAt(MATCHER_FOR_WORD, index))) {
                lastTokenWasOperator = true;
                Matcher matcher = MATCHER_FOR_LOGICAL_OPERATORS;
                final String opStr = matcher.group(1);
                if (opStr.equals(Operator.EXISTS) || opStr.equals(Operator.FORALL) || opStr.equals(Operator.INFINITE)) {
                    if (!matchAt(MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES, matcher.end())) {
                        throw new WalnutException(
                                "Operator " + opStr + " requires a list of variables: char at " +
                                        (realStartingPosition + index));
                    }

                    index = handleQuantifier();
                } else {
                    op = new LogicalOperator(
                            realStartingPosition + matcher.start(1), matcher.group(1));
                    op.put(postOrder, operatorStack);
                    index = matcher.end();
                }
            } else if (matchAt(MATCHER_FOR_RELATIONAL_OPERATORS, index)) {
                lastTokenWasOperator = true;
                Matcher matcher = MATCHER_FOR_RELATIONAL_OPERATORS;
                NumberSystem ns = NumberSystem.getComputeIfAbsent(currentNumberSystem);
                op = new RelationalOperator(realStartingPosition + matcher.start(1), matcher.group(1), ns);
                op.put(postOrder, operatorStack);
                index = matcher.end();
            } else if (matchAt(MATCHER_FOR_ARITHMETIC_OPERATORS, index)) {
                lastTokenWasOperator = true;
                Matcher matcher = MATCHER_FOR_ARITHMETIC_OPERATORS;
                NumberSystem ns = NumberSystem.getComputeIfAbsent(currentNumberSystem);
                op = new ArithmeticOperator(realStartingPosition + matcher.start(1), matcher.group(1), ns);
                op.put(postOrder, operatorStack);
                index = matcher.end();
            } else if (matchAt(MATCHER_FOR_WORD, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                lastTokenWasOperator = false;
                index = putWord(explicitNumberSystem);
            } else if (matchAt(MATCHER_FOR_FUNCTION, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                lastTokenWasOperator = false;
                index = putFunction(currentNumberSystem);
            } else if (matchAt(MATCHER_FOR_MACRO, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                index = putMacro();
            } else if (matchAt(MATCHER_FOR_VARIABLE, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                lastTokenWasOperator = false;
                t = new Variable(realStartingPosition + MATCHER_FOR_VARIABLE.start(1), MATCHER_FOR_VARIABLE.group(1));
                t.put(postOrder);
                index = MATCHER_FOR_VARIABLE.end();
            } else if (matchAt(MATCHER_FOR_NUMBER_LITERAL, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                lastTokenWasOperator = false;
                NumberSystem ns = NumberSystem.getComputeIfAbsent(currentNumberSystem);
                t = new NumberLiteral(realStartingPosition + MATCHER_FOR_NUMBER_LITERAL.start(1), UtilityMethods.parseBigInteger(MATCHER_FOR_NUMBER_LITERAL.group(1)), ns);
                t.put(postOrder);
                index = MATCHER_FOR_NUMBER_LITERAL.end();
            } else if (matchAt(MATCHER_FOR_ALPHABET_LETTER, index)) {
                if (!lastTokenWasOperator) throw WalnutException.operatorMissing(realStartingPosition + index);
                lastTokenWasOperator = false;
                t = new AlphabetLetter(realStartingPosition + MATCHER_FOR_ALPHABET_LETTER.start(1), UtilityMethods.parseInt(MATCHER_FOR_ALPHABET_LETTER.group(1)));
                t.put(postOrder);
                index = MATCHER_FOR_ALPHABET_LETTER.end();
            } else if (matchAt(MATCHER_FOR_NUMBER_SYSTEM, index)) {
                explicitNumberSystem = NumberSystem.normalizeNumberSystemToken(MATCHER_FOR_NUMBER_SYSTEM.group(R_NUMBER_SYSTEM_TOKEN));
                index = MATCHER_FOR_NUMBER_SYSTEM.end();
            } else if (matchAt(MATCHER_FOR_LEFT_PARENTHESIS, index)) {
                op = new LeftParenthesis(realStartingPosition + index);
                op.put(postOrder, operatorStack);
                numberSystems.push(explicitNumberSystem);
                index = MATCHER_FOR_LEFT_PARENTHESIS.end();
            } else if (matchAt(MATCHER_FOR_RIGHT_PARENTHESIS, index)) {
                op = new RightParenthesis(realStartingPosition + index);
                op.put(postOrder, operatorStack);
                explicitNumberSystem = numberSystems.pop();
                index = MATCHER_FOR_RIGHT_PARENTHESIS.end();
            } else if (matchAt(MATCHER_FOR_WHITESPACE, index)) {
                index = MATCHER_FOR_WHITESPACE.end();
            } else {
                throw WalnutException.undefinedToken(realStartingPosition + index);
            }
        }

        while (!operatorStack.isEmpty()) {
            op = operatorStack.pop();
            if (op.isLeftParenthesis()) {
                throw WalnutException.unbalancedParen(op.getPositionInPredicate());
            } else {
                postOrder.add(op);
            }
        }
    }

    private int handleQuantifier() {
        String[] listOfVars = MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES.group(1).split("(\\s|,)+");
        Operator op = new LogicalOperator(MATCHER_FOR_LOGICAL_OPERATORS.start(), MATCHER_FOR_LOGICAL_OPERATORS.group(1), listOfVars.length);
        op.put(postOrder, operatorStack);
        for (String var : listOfVars) {
            Token t = new Variable(MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES.start(), var);
            t.put(postOrder);
        }
        return MATCHER_FOR_LIST_OF_QUANTIFIED_VARIABLES.end();
    }

    private int putWord(String explicitNumberSystem) {
        String name = MATCHER_FOR_WORD.group(1);
        Automaton A = new Automaton(Session.getReadFileForWordsLibrary(name + TXT_EXTENSION));
        Matcher nextIndex = PATTERN_LEFT_BRACKET.matcher(predicate);
        int start = MATCHER_FOR_WORD.end();
        int count = 0;
        int end;
        while (true) {
            // The matcher has already consumed the opening bracket of this index.
            int depth = 1;
            end = start;
            while (end < predicate.length() && depth > 0) {
                char ch = predicate.charAt(end++);
                if (ch == '[') depth++;
                if (ch == ']') depth--;
            }
            if (depth != 0) throw WalnutException.unbalancedBracket(realStartingPosition + start - 1);

            String base = numberSystemOrDefault(explicitNumberSystem);
            // Infer each index separately, e.g. Fibonacci arithmetic in F[2*n+5].
            if (defWord && explicitNumberSystem == null && count < A.getArity()) {
                NumberSystem ns = A.getNS().get(count);
                if (ns != null) base = ns.getName();
            }
            Predicate index = new Predicate(base, predicate.substring(start, end - 1), realStartingPosition + start);
            count++;
            if (index.getPostOrder().isEmpty()) {
                throw new WalnutException("index " + count + " of the word " + name
                    + " cannot be empty: char at " + MATCHER_FOR_WORD.start(1));
            }
            postOrder.addAll(index.getPostOrder());
            if (!matchAt(nextIndex, end)) break;
            start = nextIndex.end();
        }
        new Word(realStartingPosition + MATCHER_FOR_WORD.start(1), name, A, count).put(postOrder);
        return end;
    }

    private record ParsedArgument(String text, int startPos) { }
    private record ParseResult(List<ParsedArgument> arguments, int endIndex) { }

    /** Split at outermost commas, starting just after the opening parenthesis. */
    private ParseResult parseParenthesizedArguments(int start) {
        List<ParsedArgument> arguments = new ArrayList<>();
        int depth = 0;
        for (int i = start; i < predicate.length(); i++) {
            char ch = predicate.charAt(i);
            if (ch == '#' || (ch == '$' && symbolicFunction == null)) {
                throw WalnutException.internalMacro(realStartingPosition + i);
            }
            if (depth == 0 && (ch == ',' || ch == ')')) {
                arguments.add(new ParsedArgument(predicate.substring(start, i), start));
                if (ch == ')') return new ParseResult(arguments, i);
                start = i + 1;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            }
        }
        throw WalnutException.unbalancedParen(realStartingPosition + predicate.length());
    }

    private int putMacro() {
        Matcher matcher = MATCHER_FOR_MACRO;
        String macro = readMacroFile(matcher.group(2)).toString();
        ParseResult parseResult = parseParenthesizedArguments(matcher.end());
        List<ParsedArgument> arguments = parseResult.arguments;

        // Replace %10 before %1, etc.
        for (int arg = arguments.size() - 1; arg >= 0; arg--) {
            macro = macro.replaceAll("%" + arg, arguments.get(arg).text);
        }

        // Insert the expanded macro back into predicate
        predicate = predicate.substring(
            0, matcher.start()) + matcher.group(1) + macro + predicate.substring(parseResult.endIndex + 1);

        initializeMatchers();
        return matcher.start();
    }

    private int putFunction(String defaultNumberSystem) {
        Matcher matcher = MATCHER_FOR_FUNCTION;
        String functionName = matcher.group(1);
        if (symbolicFunction != null && !symbolicFunction.equals(functionName)) {
            throw new WalnutException("Only $" + symbolicFunction + " is supported in a symbolic expression");
        }
        Automaton A = symbolicFunction == null ? Automaton.readAutomatonFromFile(functionName) : null;
        ParseResult parseResult = parseParenthesizedArguments(matcher.end());
        int count = 0;
        for (ParsedArgument arg : parseResult.arguments) {
            Predicate argument = new Predicate(
                defaultNumberSystem, arg.text, realStartingPosition + arg.startPos, symbolicFunction);
            if (argument.getPostOrder().isEmpty()) {
                if (parseResult.arguments.size() == 1) break; // f() has no arguments.
                throw new WalnutException("argument " + (count + 1) + " of the function " + functionName
                    + " cannot be empty: char at " + matcher.start(1));
            }
            postOrder.addAll(argument.getPostOrder());
            count++;
        }

        int position = realStartingPosition + matcher.start(1);
        if (symbolicFunction == null) {
            new Function(defaultNumberSystem, position, functionName, A, count).put(postOrder);
        } else {
            // A recurrence interprets this call later, once the hypothesis is known.
            if (count != 1) {
                throw new WalnutException("function " + functionName + " requires 1 argument: char at " + position);
            }
            new SymbolicFunction(position, functionName).put(postOrder);
        }
        return parseResult.endIndex + 1;
    }

    private static StringBuilder readMacroFile(String filename) {
        StringBuilder macro = new StringBuilder();
        try (BufferedReader in = new BufferedReader(
            new InputStreamReader(
                new FileInputStream(
                    Session.getReadFileForMacroLibrary(filename + TXT_EXTENSION)),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                macro.append(line);
            }
        } catch (IOException e) {
            Logging.printTruncatedStackTrace(e);
            throw new WalnutException("Macro does not exist: " + filename, e);
        }
        return macro;
    }

    /** A function call left unresolved for a caller that interprets the parsed postfix tokens. */
    public static final class SymbolicFunction extends Token {
        private final String name;

        private SymbolicFunction(int position, String name) {
            positionInPredicate = position;
            arity = 1;
            this.name = name;
        }

        @Override public String toString() {
            return "$" + name;
        }
    }

    public List<Token> getPostOrder() {
        return postOrder;
    }

    public String toString() {
        return UtilityMethods.genericListString(postOrder, ":");
    }
}
