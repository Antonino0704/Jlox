package jlox;

import java.util.HashMap;
import java.util.Map;

import jlox.exceptions.RuntimeError;

public class LoxInstance {
  LoxClass klass;
  private final Map<String, Object> fields = new HashMap<>();

  public LoxInstance(LoxClass klass) {
    this.klass = klass;
  }

  @Override
  public String toString() {
    return klass.name + " instance";
  }

  protected Object get(Token name) {

    if (fields.containsKey(name.lexeme)) {
      return fields.get(name.lexeme);
    }

    LoxFunction method = klass.findMethod(name.lexeme);
    if (method != null) return method.bind(this);

    throw new RuntimeError(name, "Undefined property '" + name.lexeme + "'.");
  }

  protected void set(Token name, Object value) {
    fields.put(name.lexeme, value);
  }
}
