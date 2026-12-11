package jlox;

public class Token {
  final TokenType type;
  public final String lexeme;
  final Object literal;
  final int line;
  final String file;

  public Token(TokenType type, String lexeme, Object literal, int line, String file) {
    this.type = type;
    this.lexeme = lexeme;
    this.literal = literal;
    this.line = line;
    this.file = file;
  }

  public String toString() {
    return type + " " + lexeme + " " + literal;
  }
}
