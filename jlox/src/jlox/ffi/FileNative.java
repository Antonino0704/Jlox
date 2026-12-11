package jlox.ffi;

import java.nio.file.Path;
import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;
import jlox.exceptions.NativeFileException;

public class FileNative implements LoxCallable {
  private Path dir;

  public FileNative(Path dir) {
    this.dir = dir;
  }

  @Override
  public int arity() {
    return 2;
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    try {
      String path = dir.resolve((String) arguments.get(0)).normalize().toAbsolutePath().toString();
      return new LoxFileManager(path, (String) arguments.get(1));
    } catch (ClassCastException e) {
      throw new NativeFileException(arguments.get(1).toString());
    }
  }

  @Override
  public String toString() {

    return "<file native fn>";
  }
}
