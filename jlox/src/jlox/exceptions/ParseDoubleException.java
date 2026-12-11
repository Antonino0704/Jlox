package jlox.exceptions;

public class ParseDoubleException extends RuntimeException {
  public ParseDoubleException(String string) {
    super("Error: the '" + string + "' string cannot be converted to a number");
  }
}
