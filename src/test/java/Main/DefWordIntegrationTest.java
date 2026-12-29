package Main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

class DefWordIntegrationTest {
  @TestFactory
  List<DynamicTest> defwordExamples(@TempDir Path session) throws IOException {
    String root = Session.getAddressForIntegrationTestResults();
    Session.setPathsAndNames(session + "/", root + "Global/", false);
    new Prover().dispatch("load defword_examples.txt;");

    // Compare the saved DFAOs, including numeric outputs that Boolean language equality ignores.
    Path words = Path.of(Session.getWriteAddressForWordsLibrary());
    List<DynamicTest> tests = new ArrayList<>();
    for (String name : List.of("defwordAffineFibonacci", "defwordThueMorsePlusRudinShapiro",
        "defwordScaledThueMorse", "defwordParityChoice", "defwordThreeWayChoice")) {
      tests.add(DynamicTest.dynamicTest(name, () -> Assertions.assertEquals(
          Files.readAllLines(Path.of(root, "defword", name + ".txt")),
          Files.readAllLines(words.resolve(name + ".txt")))));
    }
    return tests;
  }
}
