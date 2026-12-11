package jlox.ffi;

import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;

public class PrintRead implements LoxCallable {
  private java.util.Scanner input;

  public PrintRead() {
    input = new java.util.Scanner(System.in);
  }

  @Override
  public int arity() {
    return 1;
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    System.out.print(arguments.get(0));
    String value = input.nextLine();

    return value;
  }

  @Override
  public String toString() {

    return "<printRead native fn>";
  }
}
