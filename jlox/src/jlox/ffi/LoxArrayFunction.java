package jlox.ffi;

import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;
import jlox.exceptions.ParseDoubleException;

public class LoxArrayFunction implements LoxCallable {

  @Override
  public int arity() {
    return 1;
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    try {
      int size = (int) (double) arguments.get(0);
      return new LoxArray(size);
    } catch (Exception e) {
      throw new ParseDoubleException(arguments.get(0).toString());
    }
  }

  @Override
  public String toString() {
    return "<LoxArray native fn>";
  }
}
