package Main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;

public class ProverTest {
  @Test
  void testInfCommand() {
    Assertions.assertThrows(WalnutException.class, () -> Prover.infCommand(""));
    Assertions.assertThrows(WalnutException.class, () -> Prover.infCommand("inf NONEXISTENT"),
        WalnutException.fileDoesNotExist("inf NONEXISTENT").getMessage());

    Session.setPathsAndNamesIntegrationTests();
    Assertions.assertTrue(Prover.infCommand("inf diffbyone"));
  }

  @Test
  void testTestCommand() {
    Assertions.assertThrows(WalnutException.class, () -> Prover.testCommand(""));
    Assertions.assertThrows(WalnutException.class, () -> Prover.testCommand("test NONEXISTENT"));

    Session.setPathsAndNamesIntegrationTests();
    Assertions.assertThrows(WalnutException.class, () -> Prover.testCommand("test diffbyone"));
    Assertions.assertTrue(Prover.testCommand("test diffbyone 1"));
  }

  @Test
  void testTransduceOrdinaryAutomaton() throws IOException {
    Session.setPathsAndNamesIntegrationTests();
    Prover p = new Prover();
    // n=3 has no transitions out of its accepting state; those inputs are rejected, so they count as 0.
    p.dispatchForIntegrationTest("def is_three \"n=3\";", "def");
    p.dispatchForIntegrationTest("transduce sum_three RUNSUM2 $is_three;", "transduce");
    p.dispatchForIntegrationTest("eval n=0..7 \"sum_three[n]\";", "eval");
    Assertions.assertTrue(Logging.getCommandLog().contains("0 0 0 1 1 1 1 1"), Logging.getCommandLog());
  }

  @Test
  void testReadBuffer() {
    Prover p = new Prover();
    BufferedReader in = new BufferedReader(new StringReader("help;"));
    Assertions.assertTrue(p.readBuffer(in, false));
    Assertions.assertTrue(p.readBuffer(in, true));

    in = new BufferedReader(new StringReader("#blah\nh\nelp;\nh\nelp::"));
    Assertions.assertTrue(p.readBuffer(in, false));

    in = new BufferedReader(new StringReader("INVALIDCOMMAND;"));
    Assertions.assertTrue(p.readBuffer(in, false));

    in = new BufferedReader(new StringReader("exit;"));
    Assertions.assertFalse(p.readBuffer(in, false));
  }

  @Test
  void testDispatch() throws Exception {
    Session.setPathsAndNamesIntegrationTests();
    Prover p = new Prover();
    String command = "eval \"1=1\";";
    Assertions.assertTrue(p.dispatch(command));
    TestCase result = p.dispatchForIntegrationTest("  " + command + "  ", "eval");
    Assertions.assertTrue(result.getAutomatonPairs().get(0).automaton().fa.isTRUE_AUTOMATON());
    Assertions.assertNull(p.dispatchForIntegrationTest("# comment;", "comment"));
    Assertions.assertFalse(p.dispatch("quit;"));
    Assertions.assertNull(p.dispatchForIntegrationTest("quit;", "quit"));
  }
}
