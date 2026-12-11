package jlox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Stack;

import jlox.Expr.ArrayExpr;
import jlox.Expr.ArrayGet;
import jlox.Expr.ArraySet;
import jlox.Expr.Assign;
import jlox.Expr.Binary;
import jlox.Expr.Call;
import jlox.Expr.Get;
import jlox.Expr.Grouping;
import jlox.Expr.Literal;
import jlox.Expr.Logical;
import jlox.Expr.PostFix;
import jlox.Expr.PreFix;
import jlox.Expr.Set;
import jlox.Expr.Super;
import jlox.Expr.Ternary;
import jlox.Expr.This;
import jlox.Expr.Unary;
import jlox.Stmt.Block;
import jlox.Stmt.Break;
import jlox.Stmt.Class;
import jlox.Stmt.Do;
import jlox.Stmt.Expression;
import jlox.Stmt.Function;
import jlox.Stmt.If;
import jlox.Stmt.Module;
import jlox.Stmt.Print;
import jlox.Stmt.Return;
import jlox.Stmt.Var;
import jlox.Stmt.While;

public class Resolver implements Expr.Visitor<Void>, Stmt.Visitor<Void> {
  private final Interpreter interpreter;
  private final Stack<Map<String, Variable>> scopes = new Stack<>();
  private classType currentClass = classType.NONE;

  private FunctionType currentFunction = FunctionType.NONE;

  private static class Variable {
    final Token name;
    VariableState state;

    private Variable(Token name, VariableState state) {
      this.name = name;
      this.state = state;
    }
  }

  public Resolver(Interpreter interpreter) {
    this.interpreter = interpreter;
  }

  void resolve(List<Stmt> statements) {
    for (Stmt statement : statements) {
      resolve(statement);
    }
  }

  private enum FunctionType {
    NONE,
    FUNCTION,
    INITIALIZER,
    METHOD
  }

  private enum VariableState {
    DECLARED,
    DEFINED,
    READ
  }

  private enum classType {
    NONE,
    CLASS,
    SUBCLASS
  }

  private void resolve(Stmt stmt) {
    stmt.accept(this);
  }

  private void resolve(Expr expr) {
    expr.accept(this);
  }

  private void beginScope() {
    scopes.push(new HashMap<String, Variable>());
  }

  private void endScope() {
    Map<String, Variable> scope = scopes.pop();
    for (Entry<String, Variable> entry : scope.entrySet()) {
      if (entry.getValue().state == VariableState.DEFINED) {
        Lox.error(entry.getValue().name, "Local variable is not used");
      }
    }
  }

  private void declare(Token name) {
    if (scopes.isEmpty()) return;

    Map<String, Variable> scope = scopes.peek();
    if (scope.containsKey(name.lexeme)) {
      Lox.error(name, "Already a variable with this name in this scope.");
    }
    scope.put(name.lexeme, new Variable(name, VariableState.DECLARED));
  }

  private void define(Token name) {
    if (scopes.isEmpty()) return;
    scopes.peek().put(name.lexeme, new Variable(name, VariableState.DEFINED));
  }

  private void resolveLocal(Expr expr, Token name, boolean isRead) {
    for (int i = scopes.size() - 1; i >= 0; i--) {
      if (scopes.get(i).containsKey(name.lexeme)) {
        interpreter.resolve(expr, scopes.size() - 1 - i);
        if (isRead) {
          scopes.get(i).get(name.lexeme).state = VariableState.READ;
        }
        return;
      }
    }
  }

  private void resolveFunction(Expr.Function function, FunctionType type) {
    FunctionType enclosingFunction = currentFunction;
    currentFunction = type;
    beginScope();
    if (function.params != null) {
      for (Token param : function.params) {
        declare(param);
        define(param);
      }
    }
    resolve(function.body);
    endScope();
    currentFunction = enclosingFunction;
  }

  @Override
  public Void visitBlockStmt(Block stmt) {
    beginScope();
    resolve(stmt.statements);
    endScope();
    return null;
  }

  @Override
  public Void visitExpressionStmt(Expression stmt) {
    resolve(stmt.expression);
    return null;
  }

  @Override
  public Void visitPrintStmt(Print stmt) {
    resolve(stmt.expression);
    return null;
  }

  @Override
  public Void visitVarStmt(Var stmt) {
    declare(stmt.name);
    if (stmt.initializer != null) {
      resolve(stmt.initializer);
    }
    define(stmt.name);
    return null;
  }

  @Override
  public Void visitIfStmt(If stmt) {
    resolve(stmt.condition);
    resolve(stmt.thenBranch);
    if (stmt.elseBranch != null) resolve(stmt.elseBranch);
    return null;
  }

  @Override
  public Void visitWhileStmt(While stmt) {
    resolve(stmt.condition);
    resolve(stmt.body);
    return null;
  }

  @Override
  public Void visitBreakStmt(Break stmt) {
    return null;
  }

  @Override
  public Void visitDoStmt(Do stmt) {
    resolve(stmt.body);
    resolve(stmt.condition);
    return null;
  }

  @Override
  public Void visitFunctionStmt(Function stmt) {
    declare(stmt.name);
    define(stmt.name);

    resolveFunction(stmt.function, FunctionType.FUNCTION);
    return null;
  }

  @Override
  public Void visitReturnStmt(Return stmt) {
    if (currentFunction == FunctionType.NONE) {
      Lox.error(stmt.keyword, "Can't return from top-level code.");
    }
    if (stmt.value != null) {
      if (currentFunction == FunctionType.INITIALIZER) {
        Lox.error(stmt.keyword, "Can't return a value from an initializer");
      }
      resolve(stmt.value);
    }
    return null;
  }

  @Override
  public Void visitAssignExpr(Assign expr) {
    resolve(expr.value);
    resolveLocal(expr, expr.name, false);
    return null;
  }

  @Override
  public Void visitBinaryExpr(Binary expr) {
    resolve(expr.left);
    resolve(expr.right);
    return null;
  }

  @Override
  public Void visitGroupingExpr(Grouping expr) {
    resolve(expr.expression);
    return null;
  }

  @Override
  public Void visitLiteralExpr(Literal expr) {
    return null;
  }

  @Override
  public Void visitUnaryExpr(Unary expr) {
    resolve(expr.right);
    return null;
  }

  @Override
  public Void visitTernaryExpr(Ternary expr) {
    resolve(expr.question);
    resolve(expr.left);
    resolve(expr.right);
    return null;
  }

  @Override
  public Void visitLogicalExpr(Logical expr) {
    resolve(expr.left);
    resolve(expr.right);
    return null;
  }

  @Override
  public Void visitVariableExpr(Expr.Variable expr) {
    if (!scopes.isEmpty()
        && scopes.peek().containsKey(expr.name.lexeme)
        && scopes.peek().get(expr.name.lexeme).state == VariableState.DECLARED) {
      Lox.error(expr.name, "Can't read local variable in its own initializer");
    }
    resolveLocal(expr, expr.name, true);
    return null;
  }

  @Override
  public Void visitPostFixExpr(PostFix expr) {
    resolve(expr.expression);
    resolveLocal(expr, expr.name, true);
    return null;
  }

  @Override
  public Void visitPreFixExpr(PreFix expr) {
    resolve(expr.expression);
    resolveLocal(expr, expr.name, true);
    return null;
  }

  @Override
  public Void visitCallExpr(Call expr) {
    resolve(expr.calle);
    for (Expr argument : expr.arguments) {
      resolve(argument);
    }
    return null;
  }

  @Override
  public Void visitFunctionExpr(Expr.Function expr) {
    resolveFunction(expr, FunctionType.FUNCTION);
    return null;
  }

  @Override
  public Void visitClassStmt(Class stmt) {
    classType enclosingClass = currentClass;
    currentClass = classType.CLASS;
    declare(stmt.name);
    define(stmt.name);

    if (stmt.superclass != null && stmt.superclass.name.lexeme.equals(stmt.name.lexeme)) {
      Lox.error(stmt.superclass.name, "A class can't inherit from itself.");
    }

    if (stmt.superclass != null) {
      currentClass = classType.SUBCLASS;
      resolve(stmt.superclass);
    }
    if (stmt.superclass != null) {
      beginScope();
      scopes.peek().put("super", new Variable(stmt.superclass.name, VariableState.READ));
    }

    beginScope();

    scopes.peek().put("this", new Variable(stmt.name, VariableState.READ));

    for (Stmt.Function method : stmt.classMethods) {
      FunctionType declaration = FunctionType.METHOD;
      resolveFunction(method.function, declaration);
    }

    for (Stmt.Function method : stmt.methods) {
      FunctionType declaration = FunctionType.METHOD;
      if (method.name.lexeme.equals("init")) {
        declaration = FunctionType.INITIALIZER;
      }
      resolveFunction(method.function, declaration);
    }

    endScope();

    if (stmt.superclass != null) endScope();
    currentClass = enclosingClass;
    return null;
  }

  @Override
  public Void visitGetExpr(Get expr) {
    resolve(expr.object);
    return null;
  }

  @Override
  public Void visitSetExpr(Set expr) {
    resolve(expr.value);
    resolve(expr.object);
    return null;
  }

  @Override
  public Void visitThisExpr(This expr) {
    if (currentClass == classType.NONE) {
      Lox.error(expr.keyword, "Can't use 'this' outside of a class.");
      return null;
    }
    resolveLocal(expr, expr.keyword, true);
    return null;
  }

  @Override
  public Void visitSuperExpr(Super expr) {
    if (currentClass == classType.NONE) {
      Lox.error(expr.keyword, "Can't use 'super' outside of a class.");
    } else if (currentClass != classType.SUBCLASS) {
      Lox.error(expr.keyword, "Can't use 'super' in a class with no superclass.");
    }
    resolveLocal(expr, expr.keyword, true);
    return null;
  }

  @Override
  public Void visitModuleStmt(Module stmt) {
    declare(stmt.alias);
    define(stmt.alias);
    return null;
  }

  @Override
  public Void visitArrayGetExpr(ArrayGet expr) {
    resolve(expr.Object);
    resolve(expr.index);
    return null;
  }

  @Override
  public Void visitArraySetExpr(ArraySet expr) {
    resolve(expr.Object);
    resolve(expr.index);
    resolve(expr.value);
    return null;
  }

  @Override
  public Void visitArrayExprExpr(ArrayExpr expr) {
    for (Expr element : expr.elements) {
      resolve(element);
    }
    return null;
  }
}
