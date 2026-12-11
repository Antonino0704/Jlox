package jlox.exceptions;

public class BreakException extends RuntimeException {

  public BreakException() {
    super(null, null, false, false);
  }
}
