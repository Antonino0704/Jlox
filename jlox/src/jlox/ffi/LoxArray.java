package jlox.ffi;

import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;
import jlox.LoxInstance;
import jlox.Token;
import jlox.exceptions.ParseDoubleException;
import jlox.exceptions.RuntimeError;

public class LoxArray extends LoxInstance {
  private final Object[] elements;

  public LoxArray(int size) {
    super(null);
    elements = new Object[size];
  }

  @Override
  public Object get(Token name) {
    if (name.lexeme.equals("get")) {
      return new LoxCallable() {

        @Override
        public Object call(Interpreter interpreter, List<Object> arguments) {
          try {
            int index = (int) (double) arguments.get(0);
            return elements[index];
          } catch (ArrayIndexOutOfBoundsException e) {
            throw new RuntimeError(name, "Array Index Out Of Bounds");
          } catch (ClassCastException e2) {
            throw new ParseDoubleException(arguments.get(0).toString());
          }
        }

        @Override
        public int arity() {
          return 1;
        }
      };
    } else if (name.lexeme.equals("set")) {

      return new LoxCallable() {

        @Override
        public Object call(Interpreter interpreter, List<Object> arguments) {
          try {
            int index = (int) (double) arguments.get(0);
            Object object = arguments.get(1);
            return elements[index] = object;
          } catch (ArrayIndexOutOfBoundsException e) {
            throw new RuntimeError(name, "Array Index Out Of Bounds");
          } catch (ClassCastException e2) {
            throw new ParseDoubleException(arguments.get(0).toString());
          }
        }

        @Override
        public int arity() {
          return 2;
        }
      };
    } else if (name.lexeme.equals("len")) {
      return (double) elements.length;
    }

    throw new RuntimeError(name, "Undefined property '" + name.lexeme + "'.");
  }

  @Override
  public void set(Token name, Object value) {
    throw new RuntimeError(name, "Can't add proprieties to arrays");
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("[");
    for (int i = 0; i < elements.length; i++) {
      if (i != 0) sb.append(", ");
      sb.append(elements[i]);
    }
    sb.append("]");
    return sb.toString();
  }
}
