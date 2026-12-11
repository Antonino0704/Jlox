package jlox.ffi;

import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;
import jlox.exceptions.ParseDoubleException;

public class ToNumber implements LoxCallable {

  @Override
  public int arity() {
    return 1;
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    try {
      return Double.parseDouble((String) arguments.get(0));
    } catch (NumberFormatException a) {
      throw new ParseDoubleException((String) arguments.get(0));
    }
  }

  @Override
  public String toString() {

    return "<toNumber native fn>";
  }
}
