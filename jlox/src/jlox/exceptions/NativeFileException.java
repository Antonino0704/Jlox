package jlox.exceptions;

public class NativeFileException extends RuntimeException {
  public NativeFileException(Object string) {
    super("Error: Expect a valid path or mode but I got '" + string + "'.");
  }
}
