package Automata;

import Main.Session;
import Main.WalnutException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;

public class AutomatonReaderTest {
  private Automaton A;

  @BeforeEach
  void setUp() {
    Session.setPathsAndNamesIntegrationTests();
      A = new Automaton();
  }

  @Test
  void duplicateSymbolsInAlphabetHeader() throws IOException {
    try (BufferedReader input = new BufferedReader(new StringReader("{2,0,2,1} {1,1,0}"))) {
      AutomatonReader.firstParse(A, "header", input, 0, null);
    }
    Assertions.assertEquals(List.of(List.of(2, 0, 1), List.of(1, 0)), A.richAlphabet.getA());
    Assertions.assertEquals(6, A.getAlphabetSize());
  }

  @Test
  void testLucas() {
    AutomatonReader.readAutomaton(A, Session.getAddressForTestResources() + "LUCAS.txt");
    Assertions.assertEquals(6, A.fa.getQ());
    Assertions.assertFalse(A.fa.isFAO());
    Assertions.assertFalse(A.fa.isDeterministicAndTotal()); // not total
  }

  @Test
  void testHilbert() {
    AutomatonReader.readAutomaton(A, Session.getAddressForUnitTestResources() + "HC.txt");
    Assertions.assertEquals(8, A.fa.getQ());
    Assertions.assertTrue(A.fa.isFAO());
    Assertions.assertTrue(A.fa.isDeterministicAndTotal());
  }

  @Test
  void testTrueFalse() {
    AutomatonReader.readAutomaton(A, Session.getAddressForUnitTestResources() + "tf1.txt");
    Assertions.assertTrue(A.fa.isTRUE_FALSE_AUTOMATON());
    Assertions.assertTrue(A.fa.isTRUE_AUTOMATON());

    A = new Automaton();
    AutomatonReader.readAutomaton(A, Session.getAddressForUnitTestResources() + "tf2.txt");
    Assertions.assertTrue(A.fa.isTRUE_FALSE_AUTOMATON());
    Assertions.assertFalse( A.fa.isTRUE_AUTOMATON());
  }

  @Test
  void testTransitionDeclaredFirst() {
    // transition declared before states
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusTransitionDeclaredFirst.txt"));
  }

  @Test
  void testSymbolNotInAlphabet() {
    // "2 1 -> 1" with alphabet {0,1} {0,1} must not be silently read as another symbol
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusSymbolNotInAlphabet.txt"));
  }

  @Test
  void testNondeterministicWordAutomatonWithNegativeOutput() {
    // Outputs 0 and -1. This used to be determinized as an ordinary automaton, so -1 became 1.
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusNegativeOutputNFAO.txt"));
  }

  @Test
  void testInvalidSyntax() {
    // invalid syntax
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusInvalidSyntax.txt"));
  }

  @Test
  void testAlphabetNotMatch() {
    // Alphabet doesn't match inputs
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusAlphabetNotMatch.txt"));
  }

  @Test
  void testTrueWithConflict() {
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A,
            Session.getAddressForUnitTestResources() + "bogusTrueWithConflict.txt"));
  }

  @Test
  void testNonexistentFile() {
    // File doesn't exist
    String address = Session.getAddressForUnitTestResources() + "NONEXISTENTFILE";
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A, address),
        WalnutException.fileDoesNotExist(address).getMessage());
  }

  @Test
  void testEmptyFile() {
    Assertions.assertThrows(WalnutException.class, () ->
        AutomatonReader.readAutomaton(A, Session.getAddressForUnitTestResources() + "emptyFile.txt"));
  }

  @Test
  void testReadComments() {
    // This can be a bogus automaton
    String c = AutomatonReader.readComments(
        Session.getAddressForUnitTestResources() + "bogusTransitionDeclaredFirst.txt");
    Assertions.assertEquals("# No states declared", c);
  }
  @Test
  void testReadCommentsNonexistentFile() {
    String address = Session.getAddressForUnitTestResources() + "NONEXISTENTFILE";
    Assertions.assertThrows(WalnutException.class, () ->
            AutomatonReader.readComments(address),
        WalnutException.fileDoesNotExist(address).getMessage());
  }

  @Test
  void testReadNFA() {
    // 0 -> 0 1
    String address = Session.getAddressForUnitTestResources() + "nfaAutomaton.txt";
    AutomatonReader.readAutomaton(A, address);
    Assertions.assertTrue(A.getFa().getT().isDeterministic());
    Assertions.assertEquals(3, A.getFa().getQ()); // after determinization
  }

  @Test
  void testReadNFA2() {
    // 0 -> 0
    // 0 -> 1
    // Bug in previous versions: "0->1" overwrote "0->0"
    String address = Session.getAddressForUnitTestResources() + "nfaAutomaton2.txt";
    AutomatonReader.readAutomaton(A, address);
    Assertions.assertTrue(A.getFa().getT().isDeterministic());
    Assertions.assertEquals(3, A.getFa().getQ()); // after determinization
  }
}
