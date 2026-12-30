package Main;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {
  @Test
  void parseWithoutExecuting() {
    CommandParser parser = new CommandParser("  [export 2 BA]  def example i j \"T[i]=T[j]\"  ::");
    MetaCommands meta = new MetaCommands();
    String text = parser.parse(meta);
    assertTrue(parser.printFlag);
    assertTrue(parser.printDetails);
    assertEquals("ba", meta.getExportFormat(2));
    assertEquals("def", CommandParser.commandName(text));
    assertEquals(new CommandParser.EvalDefArguments("T[i]=T[j]", "example", " i j", null),
        CommandParser.parseEvalDef(text));
  }

  @Test
  void distinguishHeadlessAndBoundedEval() {
    assertEquals(new CommandParser.EvalDefArguments("1=1", null, null, null),
        CommandParser.parseEvalDef("eval \"1=1\""));
    assertEquals(new CommandParser.EvalDefArguments("T[i]", null, null, " i=0..7"),
        CommandParser.parseEvalDef("eval i=0..7 \"T[i]\""));
  }

  @Test
  void rejectInvalidSyntax() {
    assertThrows(WalnutException.class, () -> new CommandParser("help").parse(new MetaCommands()));
    assertThrows(WalnutException.class, () -> CommandParser.commandName("?help"));
    assertThrows(WalnutException.class, () -> CommandParser.parseEvalDef("eval i=0..7"));
  }
}
