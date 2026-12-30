package Main;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/** Reads Walnut commands from the console and command files. */
final class CommandReader {
  @FunctionalInterface
  interface Dispatcher {
    /** Return false to stop reading, including any enclosing command files. */
    boolean dispatch(String command) throws IOException;
  }

  private final Dispatcher dispatcher;

  CommandReader(Dispatcher dispatcher) {
    this.dispatcher = dispatcher;
  }

  void run(String filename) {
    if (filename != null && !readFile(filename)) return;

    // Parse commands from the console.
    System.out.println("Welcome to Walnut v" + Session.WALNUT_VERSION +
        "! Type \"help;\" to see all available commands.");
    if (Session.globalSession) {
      System.out.println("Using global Walnut session.");
    } else {
      System.out.println("Starting Walnut session: " + Session.getName());
    }
    try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
      readBuffer(in, true);
    } catch (Exception e) {
      Logging.printTruncatedStackTrace(e);
    }
  }

  boolean readFile(String filename) {
    File f = UtilityMethods.validateFile(Session.getReadAddressForCommandFiles(filename));
    try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(f)))) {
      return readBuffer(in, false);
    } catch (IOException e) {
      Logging.printTruncatedStackTrace(e);
      return true;
    }
  }

  /**
   * Takes a BufferedReader and reads from it until we hit end of file or exit command.
   * @param console = true if in = System.in
   */
  boolean readBuffer(BufferedReader in, boolean console) {
    try {
      StringBuilder buffer = new StringBuilder();
      while (true) {
        if (console) {
          System.out.print(Session.PROMPT);
        }

        String s = in.readLine();
        if (s == null) {
          return true;
        }
        s = s.strip(); // Remove spaces, Unicode-aware
        if (s.startsWith("#")) {
          System.out.println(s);
          continue;
        }

        buffer.append(s);

        if (!(s.endsWith(";") || s.endsWith(":"))) {
          // keep appending
          continue;
        }

        s = buffer.toString();
        buffer = new StringBuilder();

        if (!console) {
          System.out.println(s);
        }

        try {
          if (!dispatcher.dispatch(s)) {
            return false;
          }
        } catch (RuntimeException e) {
          Logging.printTruncatedStackTrace(e);
        }
      }
    } catch (IOException e) {
      Logging.printTruncatedStackTrace(e);
    }

    return true;
  }
}
