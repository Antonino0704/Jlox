package jlox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Parser {
  private static class ParseError extends RuntimeException {}

  private final List<Token> tokens;
  private int current = 0;
  private int loopDeep = 0;

  Parser(List<Token> tokens) {
    this.tokens = tokens;
  }

  List<Stmt> parse() {
    List<Stmt> statements = new ArrayList<Stmt>();
    while (!isAtEnd()) {
      statements.add(declaration());
    }
    return statements;
  }

  private Expr expression() {
    return assignment();
  }

  private Stmt declaration() {
    try {
      if (match(TokenType.VAR)) return varDeclaration();
      if (match(TokenType.CLASS)) return classDeclaration();
      if (match(TokenType.IMPORT)) return moduleDeclaration();
      if (check(TokenType.FUN) && checkNext(TokenType.IDENTIFIER)) {
        consume(TokenType.FUN, null);
        return function("function");
      }
      return statement();
    } catch (ParseError error) {
      synchronize();
      return null;
    }
  }

  private Stmt moduleDeclaration() {
    Token keyword = previous();
    List<Token> path = new ArrayList<>();
    do {
      path.add(consume(TokenType.IDENTIFIER, "Expect module path string after 'import'."));
    } while (match(TokenType.DOT));
    Token alias = path.get(path.size() - 1);
    if (match(TokenType.AS)) {
      alias = consume(TokenType.IDENTIFIER, "Expect module alias name.");
    }
    consume(TokenType.SEMICOLON, "Expect ';' after import");
    return new Stmt.Module(keyword, path, alias);
  }

  private Stmt classDeclaration() {
    Token name = consume(TokenType.IDENTIFIER, "Expect class name.");

    Expr.Variable superclass = null;
    if (match(TokenType.LESS)) {
      consume(TokenType.IDENTIFIER, "Expect superclass name");
      superclass = new Expr.Variable(previous());
    }

    consume(TokenType.LEFT_BRACE, "Expect '{' before class body.");

    List<Stmt.Function> methods = new ArrayList<>();
    List<Stmt.Function> classMethods = new ArrayList<>();
    while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
      if (match(TokenType.META)) classMethods.add(function("method"));
      else methods.add(function("method"));
    }

    consume(TokenType.RIGHT_BRACE, "Expect '}' after class body.");
    return new Stmt.Class(name, superclass, methods, classMethods);
  }

  private Stmt statement() {
    if (match(TokenType.PRINT)) return printStatement();
    if (match(TokenType.WHILE)) return whileStatement();
    if (match(TokenType.LEFT_BRACE)) return new Stmt.Block(block());
    if (match(TokenType.FOR)) return forStatement();
    if (match(TokenType.IF)) return ifStatement();
    if (match(TokenType.BREAK)) return breakStatement();
    if (match(TokenType.DO)) return doWhileStatement();
    if (match(TokenType.RETURN)) return returnStatement();
    return expressionStatement();
  }

  private Stmt breakStatement() {
    if (loopDeep == 0) {
      error(previous(), "Must be into loop");
    }
    consume(TokenType.SEMICOLON, "Expect ';' after 'break'.");
    return new Stmt.Break();
  }

  private Stmt forStatement() {
    consume(TokenType.LEFT_PAREN, "Expect '(' after 'for'.");
    Stmt initializer;
    if (match(TokenType.SEMICOLON)) {
      initializer = null;
    } else if (match(TokenType.VAR)) {
      initializer = varDeclaration();
    } else {
      initializer = expressionStatement();
    }

    Expr condition = null;
    if (!check(TokenType.SEMICOLON)) {
      condition = expression();
    }
    consume(TokenType.SEMICOLON, "Expect ';' after loop condition.");

    Expr increment = null;
    if (!check(TokenType.RIGHT_PAREN)) {
      increment = expression();
    }
    consume(TokenType.RIGHT_PAREN, "Expect ')' after loop clauses.");

    try {
      loopDeep++;
      Stmt body = statement();

      if (increment != null) {
        body = new Stmt.Block(Arrays.asList(body, new Stmt.Expression(increment)));
      }

      if (condition == null) condition = new Expr.Literal(true);
      body = new Stmt.While(condition, body);

      if (initializer != null) {
        body = new Stmt.Block(Arrays.asList(initializer, body));
      }
      return body;
    } finally {
      loopDeep--;
    }
  }

  private Stmt ifStatement() {
    consume(TokenType.LEFT_PAREN, "Expect '(' after 'if'.");
    Expr condition = expression();
    consume(TokenType.RIGHT_PAREN, "Expect ')' after 'if condition'.");
    Stmt thenBranch = statement();
    Stmt elseBranch = null;

    if (match(TokenType.ELIF)) {
      elseBranch = ifStatement();
    }

    if (match(TokenType.ELSE)) {
      elseBranch = statement();
    }

    return new Stmt.If(condition, thenBranch, elseBranch);
  }

  private Stmt printStatement() {
    Expr value = expression();
    consume(TokenType.SEMICOLON, "Expect ';' after value.");
    return new Stmt.Print(value);
  }

  private Stmt returnStatement() {
    Token keyword = previous();
    Expr value = null;
    if (!check(TokenType.SEMICOLON)) {
      value = expression();
    }
    consume(TokenType.SEMICOLON, "'Expect ';' after return value.");
    return new Stmt.Return(keyword, value);
  }

  private Stmt varDeclaration() {
    Token name = consume(TokenType.IDENTIFIER, "Expect variable name.");

    Expr initializer = null;
    if (match(TokenType.LEFT_BRACKET)) {
      Token leftBracket = previous();
      Expr size = expression();
      consume(TokenType.RIGHT_BRACKET, "Expect ']' after array size.");

      Token arrayName =
          new Token(TokenType.IDENTIFIER, "Array", null, leftBracket.line, leftBracket.file);
      Expr callee = new Expr.Variable(arrayName);
      initializer = new Expr.Call(callee, leftBracket, List.of(size));
    } else if (match(TokenType.EQUAL)) {
      initializer = expression();
    }

    consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.");
    return new Stmt.Var(name, initializer);
  }

  private Stmt whileStatement() {
    consume(TokenType.LEFT_PAREN, "Expect '(' after 'while'.");
    Expr condition = expression();
    consume(TokenType.RIGHT_PAREN, "Expect ')' after 'while condition'.");

    try {
      loopDeep++;
      Stmt body = statement();

      return new Stmt.While(condition, body);
    } finally {
      loopDeep--;
    }
  }

  private Stmt doWhileStatement() {
    try {
      loopDeep++;
      Stmt body = statement();
      consume(TokenType.WHILE, "Expect 'while' after 'do'");
      consume(TokenType.LEFT_PAREN, "Expect '(' after 'while'.");
      Expr condition = expression();
      consume(TokenType.RIGHT_PAREN, "Expect ')' after 'while condition'.");
      consume(TokenType.SEMICOLON, "Expect ';' after value.");

      return new Stmt.Do(body, condition);

    } finally {
      loopDeep--;
    }
  }

  private Stmt expressionStatement() {
    Expr expr = expression();
    consume(TokenType.SEMICOLON, "Expect ';' after value.");
    return new Stmt.Expression(expr);
  }

  private Stmt.Function function(String kind) {
    Token name = consume(TokenType.IDENTIFIER, "Expect " + kind + " name.");
    Expr.Function body = null;
    if (!kind.equals("method") || check(TokenType.LEFT_PAREN)) {
      consume(TokenType.LEFT_PAREN, "Expect '(' after " + kind + " name.");
      body = functionBody(kind);
    } else {
      body = functionBody("getters");
    }
    return new Stmt.Function(name, body);
  }

  private Expr.Function functionBody(String kind) {
    List<Token> parameters = null;
    if (!kind.equals("getters")) {
      parameters = new ArrayList<Token>();
      if (!check(TokenType.RIGHT_PAREN)) {

        do {
          if (parameters.size() >= 255) {
            error(peek(), "Can't have more than 255 parameters.");
          }
          parameters.add(consume(TokenType.IDENTIFIER, "Expect parameter name."));
        } while (match(TokenType.COMMA));
      }
      consume(TokenType.RIGHT_PAREN, "Expect ')' after parameters.");
    }
    if (kind.equals("Lambda function")) {
      consume(TokenType.EQUAL, "Expect '=' after ')'");
      consume(TokenType.GREATER, "Expect '>' after '='");
    }
    consume(TokenType.LEFT_BRACE, "Expect '{' before " + kind + " body.");
    List<Stmt> body = block();
    return new Expr.Function(parameters, body);
  }

  private List<Stmt> block() {
    List<Stmt> statements = new ArrayList<Stmt>();

    while (!check(TokenType.RIGHT_BRACE) && !isAtEnd()) {
      statements.add(declaration());
    }

    consume(TokenType.RIGHT_BRACE, "Expect '}' after block.");
    return statements;
  }

  private Expr assignment() {
    Expr expr = comma();

    if (match(TokenType.EQUAL)) {
      Token equals = previous();
      Expr value = assignment();

      if (expr instanceof Expr.Variable) {
        Token name = ((Expr.Variable) expr).name;
        return new Expr.Assign(name, value);
      } else if (expr instanceof Expr.Get) {
        Expr.Get get = (Expr.Get) expr;
        return new Expr.Set(get.object, get.name, value);
      } else if (expr instanceof Expr.ArrayGet) {
        Expr.ArrayGet get = (Expr.ArrayGet) expr;
        return new Expr.ArraySet(get.Object, get.name, get.index, value);
      }
      error(equals, "Invalid assignment target.");
    }
    return expr;
  }

  // ternary (',' ternary)*
  private Expr comma() {
    Expr expr = ternary();

    while (match(TokenType.COMMA)) {
      Token operator = previous();
      Expr right = ternary();
      expr = new Expr.Binary(expr, operator, right);
    }
    return expr;
  }

  // equality '?' expression ':' ternary | equality
  private Expr ternary() {
    Expr expr = or();

    if (match(TokenType.QUESTION)) {
      Expr left = expression();
      consume(TokenType.COLON, "Expect ':'");
      Expr right = ternary();
      expr = new Expr.Ternary(expr, left, right);
    }

    return expr;
  }

  private Expr or() {
    Expr expr = and();

    while (match(TokenType.OR)) {
      Token operator = previous();
      Expr right = and();
      expr = new Expr.Logical(expr, operator, right);
    }
    return expr;
  }

  private Expr and() {
    Expr expr = equality();

    while (match(TokenType.AND)) {
      Token operator = previous();
      Expr right = equality();
      expr = new Expr.Logical(expr, operator, right);
    }
    return expr;
  }

  private Expr equality() {
    Expr expr = comparison();

    while (match(TokenType.BANG_EQUAL, TokenType.EQUAL_EQUAL)) {
      Token operator = previous();
      Expr right = comparison();
      expr = new Expr.Binary(expr, operator, right);
    }
    return expr;
  }

  private Expr comparison() {
    Expr expr = term();

    while (match(
        TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)) {
      Token operator = previous();
      Expr right = term();
      expr = new Expr.Binary(expr, operator, right);
    }

    return expr;
  }

  private Expr term() {
    Expr expr = factor();

    while (match(TokenType.MINUS, TokenType.PLUS)) {
      Token operator = previous();
      Expr right = factor();
      expr = new Expr.Binary(expr, operator, right);
    }

    return expr;
  }

  private Expr factor() {
    Expr expr = unary();

    while (match(TokenType.SLASH, TokenType.STAR, TokenType.MODULO)) {
      Token operator = previous();
      Expr right = unary();
      expr = new Expr.Binary(expr, operator, right);
    }

    return expr;
  }

  private Expr unary() {
    if (match(TokenType.BANG, TokenType.MINUS)) {
      Token operator = previous();
      Expr right = unary();
      return new Expr.Unary(operator, right);
    }
    return preFix();
  }

  // preFix -> postFix | (preFix)? postFix
  private Expr preFix() {
    if (match(TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
      Token operator = previous();
      Expr expr = postFix();
      if (expr instanceof Expr.Variable) {
        Token name = ((Expr.Variable) expr).name;
        return new Expr.PreFix(name, expr, operator);
      } else if (expr instanceof Expr.ArrayGet) {
        if (((Expr.ArrayGet) expr).Object instanceof Expr.Variable) {
          Token name = ((Expr.Variable) ((Expr.ArrayGet) expr).Object).name;
          Expr index = ((Expr.ArrayGet) expr).index;
          return new Expr.PreFix(name, index, operator);
        }
      }
      error(operator, "Invalid assignment target.");
    }
    return postFix();
  }

  // postFix -> primary | primary (postFix)?
  private Expr postFix() {
    Expr expr = call();

    if (match(TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
      Token operator = previous();

      if (expr instanceof Expr.ArrayGet) {
        if (((Expr.ArrayGet) expr).Object instanceof Expr.Variable) {
          Token name = ((Expr.Variable) ((Expr.ArrayGet) expr).Object).name;
          Expr index = ((Expr.ArrayGet) expr).index;
          expr = new Expr.PostFix(name, index, operator);
        }
      } else if (expr instanceof Expr.Variable) {
        Token name = ((Expr.Variable) expr).name;
        expr = new Expr.PostFix(name, expr, operator);
      } else error(operator, "Invalid assignment target.");
    }
    return expr;
  }

  private Expr call() {
    Expr expr = primary();

    while (true) {
      if (match(TokenType.LEFT_PAREN)) {
        expr = finishCall(expr);
      } else if (match(TokenType.DOT)) {
        Token name = consume(TokenType.IDENTIFIER, "Expect propriety name after '.'.");
        expr = new Expr.Get(expr, name);
      } else if (match(TokenType.LEFT_BRACKET)) {
        Token leftBracket = previous();
        Expr index = expression();
        consume(TokenType.RIGHT_BRACKET, "Expect ']' after index.");
        expr = new Expr.ArrayGet(expr, leftBracket, index);
      } else {
        break;
      }
    }

    return expr;
  }

  private Expr finishCall(Expr callee) {
    List<Expr> arguments = new ArrayList<>();
    if (!check(TokenType.RIGHT_PAREN)) {
      do {
        if (arguments.size() >= 255) {
          error(peek(), "Can't have more than 255 arguments.");
        }
        arguments.add(ternary());
      } while (match(TokenType.COMMA));
    }
    Token paren = consume(TokenType.RIGHT_PAREN, "Expect ')' after arguments.");
    return new Expr.Call(callee, paren, arguments);
  }

  private Expr primary() {
    if (match(TokenType.FALSE)) return new Expr.Literal(false);
    if (match(TokenType.TRUE)) return new Expr.Literal(true);
    if (match(TokenType.NIL)) return new Expr.Literal(null);
    if (match(TokenType.FUN)) {
      consume(TokenType.LEFT_PAREN, "Expect '(' after lambda function.");
      return functionBody("Lambda function");
    }

    if (match(TokenType.NUMBER, TokenType.STRING)) {
      return new Expr.Literal(previous().literal);
    }

    if (match(TokenType.SUPER)) {
      Token keyword = previous();
      consume(TokenType.DOT, "Expect '.' after 'super'.");
      Token method = consume(TokenType.IDENTIFIER, "Expect superclass method name.");
      return new Expr.Super(keyword, method);
    }

    if (match(TokenType.THIS)) return new Expr.This(previous());

    if (match(TokenType.IDENTIFIER)) {
      return new Expr.Variable(previous());
    }

    if (match(TokenType.LEFT_BRACKET)) {
      Token name = previous();
      List<Expr> elements = new ArrayList<Expr>();
      if (!check(TokenType.RIGHT_BRACKET)) {
        do {
          elements.add(ternary());
        } while (match(TokenType.COMMA));
      }
      consume(TokenType.RIGHT_BRACKET, "Expect ']' after array elements.");
      return new Expr.ArrayExpr(name, elements);
    }

    if (match(TokenType.LEFT_PAREN)) {
      Expr expr = expression();
      consume(TokenType.RIGHT_PAREN, "Expect ')' after espression.");
      return new Expr.Grouping(expr);
    }
    throw error(peek(), "Expect expression.");
  }

  private boolean match(TokenType... types) {
    for (TokenType type : types) {
      if (check(type)) {
        advance();
        return true;
      }
    }

    return false;
  }

  private boolean check(TokenType type) {
    if (isAtEnd()) return false;
    return peek().type == type;
  }

  private boolean checkNext(TokenType type) {
    if (isAtEnd()) return false;
    if (tokens.get(current + 1).type == TokenType.EOF) return false;
    return tokens.get(current + 1).type == type;
  }

  private Token advance() {
    if (!isAtEnd()) current++;
    return previous();
  }

  private boolean isAtEnd() {
    return peek().type == TokenType.EOF;
  }

  private Token peek() {
    return tokens.get(current);
  }

  private Token previous() {
    return tokens.get(current - 1);
  }

  private ParseError error(Token token, String message) {
    Lox.error(token, message);
    return new ParseError();
  }

  private Token consume(TokenType type, String message) {
    if (check(type)) return advance();
    throw error(peek(), message);
  }

  private void synchronize() {
    advance();

    while (!isAtEnd()) {

      if (previous().type == TokenType.SEMICOLON) return;

      switch (peek().type) {
        case TokenType.CLASS:
        case TokenType.FUN:
        case TokenType.FOR:
        case TokenType.RETURN:
        case TokenType.VAR:
        case TokenType.IF:
        case TokenType.WHILE:
        case TokenType.PRINT:
        case TokenType.DO:
        case TokenType.BREAK:
          return;
      }

      advance();
    }
  }
}
