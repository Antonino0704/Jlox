package jlox;

import java.util.List;

public abstract class Expr {
  interface Visitor<R> {
    R visitAssignExpr(Assign expr);

    R visitBinaryExpr(Binary expr);

    R visitGroupingExpr(Grouping expr);

    R visitLiteralExpr(Literal expr);

    R visitUnaryExpr(Unary expr);

    R visitTernaryExpr(Ternary expr);

    R visitLogicalExpr(Logical expr);

    R visitVariableExpr(Variable expr);

    R visitPostFixExpr(PostFix expr);

    R visitPreFixExpr(PreFix expr);

    R visitCallExpr(Call expr);

    R visitGetExpr(Get expr);

    R visitSetExpr(Set expr);

    R visitFunctionExpr(Function expr);

    R visitThisExpr(This expr);

    R visitSuperExpr(Super expr);

    R visitArrayGetExpr(ArrayGet expr);

    R visitArraySetExpr(ArraySet expr);

    R visitArrayExprExpr(ArrayExpr expr);
  }

  static class Assign extends Expr {
    Assign(Token name, Expr value) {
      this.name = name;
      this.value = value;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitAssignExpr(this);
    }

    final Token name;
    final Expr value;
  }

  static class Binary extends Expr {
    Binary(Expr left, Token operator, Expr right) {
      this.left = left;
      this.operator = operator;
      this.right = right;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitBinaryExpr(this);
    }

    final Expr left;
    final Token operator;
    final Expr right;
  }

  static class Grouping extends Expr {
    Grouping(Expr expression) {
      this.expression = expression;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitGroupingExpr(this);
    }

    final Expr expression;
  }

  static class Literal extends Expr {
    Literal(Object value) {
      this.value = value;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitLiteralExpr(this);
    }

    final Object value;
  }

  static class Unary extends Expr {
    Unary(Token operator, Expr right) {
      this.operator = operator;
      this.right = right;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitUnaryExpr(this);
    }

    final Token operator;
    final Expr right;
  }

  static class Ternary extends Expr {
    Ternary(Expr question, Expr left, Expr right) {
      this.question = question;
      this.left = left;
      this.right = right;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitTernaryExpr(this);
    }

    final Expr question;
    final Expr left;
    final Expr right;
  }

  static class Logical extends Expr {
    Logical(Expr left, Token operator, Expr right) {
      this.left = left;
      this.operator = operator;
      this.right = right;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitLogicalExpr(this);
    }

    final Expr left;
    final Token operator;
    final Expr right;
  }

  static class Variable extends Expr {
    Variable(Token name) {
      this.name = name;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitVariableExpr(this);
    }

    final Token name;
  }

  static class PostFix extends Expr {
    PostFix(Token name, Expr expression, Token operator) {
      this.name = name;
      this.expression = expression;
      this.operator = operator;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitPostFixExpr(this);
    }

    final Token name;
    final Expr expression;
    final Token operator;
  }

  static class PreFix extends Expr {
    PreFix(Token name, Expr expression, Token operator) {
      this.name = name;
      this.expression = expression;
      this.operator = operator;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitPreFixExpr(this);
    }

    final Token name;
    final Expr expression;
    final Token operator;
  }

  static class Call extends Expr {
    Call(Expr calle, Token paren, List<Expr> arguments) {
      this.calle = calle;
      this.paren = paren;
      this.arguments = arguments;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitCallExpr(this);
    }

    final Expr calle;
    final Token paren;
    final List<Expr> arguments;
  }

  static class Get extends Expr {
    Get(Expr object, Token name) {
      this.object = object;
      this.name = name;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitGetExpr(this);
    }

    final Expr object;
    final Token name;
  }

  static class Set extends Expr {
    Set(Expr object, Token name, Expr value) {
      this.object = object;
      this.name = name;
      this.value = value;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitSetExpr(this);
    }

    final Expr object;
    final Token name;
    final Expr value;
  }

  static class Function extends Expr {
    Function(List<Token> params, List<Stmt> body) {
      this.params = params;
      this.body = body;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitFunctionExpr(this);
    }

    final List<Token> params;
    final List<Stmt> body;
  }

  static class This extends Expr {
    This(Token keyword) {
      this.keyword = keyword;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitThisExpr(this);
    }

    final Token keyword;
  }

  static class Super extends Expr {
    Super(Token keyword, Token method) {
      this.keyword = keyword;
      this.method = method;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitSuperExpr(this);
    }

    final Token keyword;
    final Token method;
  }

  static class ArrayGet extends Expr {
    ArrayGet(Expr Object, Token name, Expr index) {
      this.Object = Object;
      this.name = name;
      this.index = index;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitArrayGetExpr(this);
    }

    final Expr Object;
    final Token name;
    final Expr index;
  }

  static class ArraySet extends Expr {
    ArraySet(Expr Object, Token name, Expr index, Expr value) {
      this.Object = Object;
      this.name = name;
      this.index = index;
      this.value = value;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitArraySetExpr(this);
    }

    final Expr Object;
    final Token name;
    final Expr index;
    final Expr value;
  }

  static class ArrayExpr extends Expr {
    ArrayExpr(Token name, List<Expr> elements) {
      this.name = name;
      this.elements = elements;
    }

    @Override
    <R> R accept(Visitor<R> visitor) {
      return visitor.visitArrayExprExpr(this);
    }

    final Token name;
    final List<Expr> elements;
  }

  abstract <R> R accept(Visitor<R> visitor);
}
