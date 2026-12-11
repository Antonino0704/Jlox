package jlox;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import jlox.exceptions.RuntimeError;

public class Lox {
  private static Interpreter interpreter;
  static boolean hadError = false;
  private static boolean hadRuntimeError = false;

  public static void main(String[] args) throws IOException {
    if (args.length > 1) {
      System.out.println("Usage: jlox [script]");
      System.exit(64);
    } else if (args.length == 1) {
      if (args[0].endsWith(".lox")) {
        interpreter = new Interpreter(Paths.get(args[0]).getParent());
        try {
          runFile(args[0]);
        } catch (IOException e) {
          System.out.println("File not found.");
          System.exit(65);
        }
      } else {
        System.out.println("The script must be .lox");
        System.exit(65);
      }
    } else {
      interpreter = new Interpreter(Paths.get("."));
      runPromt();
    }
  }

  private static void runPromt() throws IOException {
    InputStreamReader input = new InputStreamReader(System.in);
    BufferedReader reader = new BufferedReader(input);

    for (; ; ) {
      System.out.print("> ");
      String line = reader.readLine();
      if (line == null) break;
      run(line, Paths.get(".").toString());
      hadError = false;
    }
  }

  private static void runFile(String path) throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get(path));
    run(new String(bytes, Charset.defaultCharset()), Paths.get(path).toString());
    if (hadError) {
      System.exit(65);
    }
    if (hadRuntimeError) System.exit(70);
  }

  private static void run(String source, String file) {
    Scanner scanner = new Scanner(source, file);
    List<Token> tokens = scanner.scanTokens();

    Parser parser = new Parser(tokens);
    List<Stmt> statements = parser.parse();

    if (hadError) return;
    Resolver resolver = new Resolver(interpreter);
    resolver.resolve(statements);

    if (hadError) return;

    interpreter.interpret(statements);
  }

  static void error(int line, String message, String file) {
    report(line, "", message, file);
  }

  static void runtimeError(RuntimeError error) {
    System.out.println(
        error.getMessage() + "\n[line " + error.token.line + "]; [file " + error.token.file + "]");
    hadRuntimeError = true;
  }

  private static void report(int line, String where, String message, String file) {
    System.out.println(file + " [line " + line + "] Error" + where + ": " + message);
    hadError = true;
  }

  static void error(Token token, String message) {
    if (token.type == TokenType.EOF) {
      report(token.line, " at end", message, token.file);
    } else {
      report(token.line, " at '" + token.lexeme + "'", message, token.file);
    }
  }
}
