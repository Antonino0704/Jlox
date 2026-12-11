package jlox.ffi;

import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;

public class ReadCli implements LoxCallable {
  private java.util.Scanner input;

  public ReadCli() {
    input = new java.util.Scanner(System.in);
  }

  @Override
  public int arity() {
    return 0;
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    String value = input.nextLine();

    return value;
  }

  @Override
  public String toString() {

    return "<read native fn>";
  }
}
