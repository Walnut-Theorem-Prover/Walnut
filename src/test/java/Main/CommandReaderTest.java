package Main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

class CommandReaderTest {
  @Test
  void testCommandBoundaries() {
    List<String> commands = new ArrayList<>();
    CommandReader reader = new CommandReader(commands::add);
    String input = "  he  \n  # comment;\n lp; \nhelp:\nhelp::\nunfinished";
    Assertions.assertTrue(reader.readBuffer(new BufferedReader(new StringReader(input)), false));
    Assertions.assertEquals(List.of("help;", "help:", "help::"), commands);
  }

  @Test
  void testQuitInLoadedFile() throws IOException {
    Session.setPathsAndNamesIntegrationTests();
    BufferedReader in = new BufferedReader(new StringReader("load quit_from_load.txt;\nhelp;"));
    Assertions.assertFalse(new Prover().readBuffer(in, false));
    Assertions.assertEquals("help;", in.readLine());
  }
}
