package Automata;

import Main.Session;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class TransducerTest {
    @Test
    void testTransducerRUNSUM2_T() {
        Session.setPathsAndNamesIntegrationTests();
        Session.cleanPathsAndNamesIntegrationTest();
        // Adapting an integration test to a unit test
        StringBuilder log = new StringBuilder();

        Automaton M =  new Automaton(Session.getReadFileForWordsLibrary("T.txt"));
        Assertions.assertEquals(2, M.fa.getQ());
        Assertions.assertEquals(
                "[{0=>[0], 1=>[1]}, {0=>[1], 1=>[0]}]",
                M.getFa().getT().getNfaD().toString());

        Transducer T = new Transducer(Session.getTransducerFile("RUNSUM2.txt"));
        Automaton C = T.transduceNonDeterministic(M);
        Assertions.assertEquals(
                "[{0=>[0], 1=>[1]}, {0=>[2], 1=>[3]}, {0=>[4], 1=>[5]}, {0=>[6], 1=>[7]}, {0=>[4], 1=>[5]}, {0=>[6], 1=>[7]}, {0=>[0], 1=>[1]}, {0=>[2], 1=>[3]}]",
                C.getFa().getT().getNfaD().toString());
    }

    @Test
    void testPartialWord() {
        Session.setPathsAndNamesIntegrationTests();
        // Outputs 5 at n=0 and 9 at n=1, and is undefined elsewhere. The transducer maps 5 to 4 and 9 to 0.
        Automaton M = new Automaton(Session.getReadFileForWordsLibrary("partial_word.txt"));
        Transducer T = new Transducer(Session.getAddressForUnitTestResources() + "transducerFiveNine.txt");
        Automaton C = T.transduceNonDeterministic(M);
        Assertions.assertEquals("[4, 0]", C.getFa().getO().toString());
        Assertions.assertEquals("[{0=>[0], 1=>[1]}, {}]", C.getFa().getT().getNfaD().toString());
    }

    @Test
    void testExtremeOutputs() {
        Session.setPathsAndNamesIntegrationTests();
        // F is undefined on invalid representations, so its dead state needs an output other than these two.
        Automaton M = new Automaton(Session.getReadFileForWordsLibrary("F.txt"));
        Transducer T = new Transducer(Session.getAddressForUnitTestResources() + "transducerExtremes.txt");
        Automaton C = T.transduceNonDeterministic(M);
        Assertions.assertEquals("[-2147483648, 2147483647]", C.getFa().getO().toString());
        Assertions.assertEquals(M.getFa().getT().getNfaD().toString(), C.getFa().getT().getNfaD().toString());
    }
}
