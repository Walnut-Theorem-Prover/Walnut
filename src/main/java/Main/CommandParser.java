package Main;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static Main.Prover.RE_EVAL_BINDING;
import static Main.Prover.RE_IDENTIFIER;
import static Main.Prover.RE_START;

/** Parses complete Walnut commands without executing them. */
final class CommandParser {
  private static final Pattern PAT_FOR_CMD = Pattern.compile(RE_START + "\\w+");

  // eval/def [<name> [<space-separated variables for matrix>]] "<predicate>"
  private static final String RE_FOR_eval_def_CMDS =
      RE_START + "(eval|def)(?:\\s+(" + RE_IDENTIFIER + ")((?:\\s+" + RE_IDENTIFIER + ")*))?\\s+\"(.*)\"";
  private static final int ED_NAME = 2, ED_FREE_VARIABLES = 3, ED_PREDICATE = 4;
  private static final Pattern PAT_FOR_eval_def_CMDS = Pattern.compile(RE_FOR_eval_def_CMDS);

  private static final String RE_FOR_eval_def_output_CMD =
      RE_START + "(eval|def)((?:\\s+" + RE_EVAL_BINDING + ")+)\\s+\"(.*)\"";
  private static final int EDO_BINDINGS = 2, EDO_PREDICATE = 3;
  private static final Pattern PAT_FOR_eval_def_output_CMD = Pattern.compile(RE_FOR_eval_def_output_CMD);

  private final String input;
  final boolean printFlag;
  final boolean printDetails;

  CommandParser(String input) {
    this.input = input;
    printFlag = input.endsWith(":");
    printDetails = input.endsWith("::");
  }

  String parse(MetaCommands metaCommands) {
    if (!printFlag && !input.endsWith(";")) {
      throw WalnutException.invalidCommand(input);
    }
    String text = input.substring(0, input.length() - (printDetails ? 2 : 1)).strip();
    return metaCommands.parseMetaCommands(text, printDetails);
  }

  static String commandName(String s) {
    Matcher matcher = PAT_FOR_CMD.matcher(s);
    if (!matcher.find()) throw WalnutException.invalidCommand(s);
    return matcher.group();
  }

  record EvalDefArguments(String predicate, String name, String freeVariables, String bindings) {}

  /** Try the bounded output form first. The ordinary form also permits a missing name. */
  static EvalDefArguments parseEvalDef(String s) {
    Matcher output = PAT_FOR_eval_def_output_CMD.matcher(s);
    if (output.matches()) {
      return new EvalDefArguments(output.group(EDO_PREDICATE), null, null, output.group(EDO_BINDINGS));
    }
    Matcher m = ProverHelper.matchOrFail(PAT_FOR_eval_def_CMDS, s, "eval/def");
    return new EvalDefArguments(m.group(ED_PREDICATE), m.group(ED_NAME), m.group(ED_FREE_VARIABLES), null);
  }
}
