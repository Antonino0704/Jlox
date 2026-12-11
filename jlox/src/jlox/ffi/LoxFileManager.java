package jlox.ffi;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

import jlox.Interpreter;
import jlox.LoxCallable;
import jlox.LoxInstance;
import jlox.Token;
import jlox.exceptions.NativeFileException;
import jlox.exceptions.RuntimeError;

public class LoxFileManager extends LoxInstance {
  BufferedReader bfr;
  BufferedWriter bfw;
  String file;

  public LoxFileManager(String file, String type) {
    super(null);
    this.file = file;
    if (type.equals("w") || type.equals("a")) {
      try {
        bfw = new BufferedWriter(new FileWriter(new File(file), type.equals("a")));
      } catch (IOException e) {
        throw new NativeFileException(file);
      }
    } else if (type.equals("r")) {
      try {
        bfr = new BufferedReader(new FileReader(new File(file)));
      } catch (FileNotFoundException e) {
        throw new NativeFileException(file);
      }
    } else {
      throw new NativeFileException(type);
    }
  }

  @Override
  public Object get(Token name) {
    if (name.lexeme.equals("read")) {
      return new LoxCallable() {

        @Override
        public Object call(Interpreter interpreter, List<Object> arguments) {
          try {
            if (bfr != null) return bfr.readLine();
            close();
            throw new RuntimeError(name, "Error: 'r' mode is required to perform this operation.");
          } catch (IOException e) {
            close();
            throw new RuntimeError(name, "Error reading the file " + file);
          }
        }

        @Override
        public int arity() {
          return 0;
        }
      };
    } else if (name.lexeme.equals("write")) {
      return new LoxCallable() {

        @Override
        public Object call(Interpreter interpreter, List<Object> arguments) {
          try {
            if (bfw != null) {
              bfw.write((String) arguments.get(0));
              return null;
            }
            close();
            throw new RuntimeError(name, "Error: 'w' mode is required to perform this operation.");
          } catch (IOException e) {
            close();
            throw new RuntimeError(name, "Error writing the file " + file);
          } catch (ClassCastException e) {
            throw new RuntimeError(
                name,
                "The text must be a string. Can't write the '"
                    + arguments.get(0).toString()
                    + "'.");
          }
        }

        @Override
        public int arity() {
          return 1;
        }
      };
    } else if (name.lexeme.equals("close")) {
      return new LoxCallable() {

        @Override
        public Object call(Interpreter interpreter, List<Object> arguments) {
          try {
            if (bfr != null) {
              bfr.close();
            }
            if (bfw != null) {
              bfw.close();
            }
            return null;
          } catch (IOException e) {
            throw new RuntimeError(name, "Error with colsing the file " + file);
          }
        }

        @Override
        public int arity() {
          return 0;
        }
      };
    }
    throw new RuntimeError(name, "Undefined property '" + name.lexeme + "'.");
  }

  private void close() {
    try {
      if (bfr != null) {
        bfr.close();
      }
      if (bfw != null) {
        bfw.close();
      }
    } catch (IOException e) {

    }
  }

  @Override
  public void set(Token name, Object value) {
    throw new RuntimeError(name, "Can't add proprieties to File Manager");
  }

  @Override
  public String toString() {
    return "<fileManager native fn>";
  }
}
