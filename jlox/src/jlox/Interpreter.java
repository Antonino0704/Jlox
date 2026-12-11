package jlox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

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
import jlox.Expr.Variable;
import jlox.Stmt.Block;
import jlox.Stmt.Break;
import jlox.Stmt.Class;
import jlox.Stmt.Do;
import jlox.Stmt.Expression;
import jlox.Stmt.Function;
import jlox.Stmt.If;
import jlox.Stmt.Module;
import jlox.Stmt.Print;
import jlox.Stmt.Var;
import jlox.Stmt.While;
import jlox.exceptions.BreakException;
import jlox.exceptions.NativeFileException;
import jlox.exceptions.ParseDoubleException;
import jlox.exceptions.Return;
import jlox.exceptions.RuntimeError;
import jlox.ffi.FileNative;
import jlox.ffi.LoxArray;
import jlox.ffi.LoxArrayFunction;
import jlox.ffi.PrintRead;
import jlox.ffi.ReadCli;
import jlox.ffi.ToNumber;

public class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor<Void> {
  Environment globals = new Environment();
  private Environment environment = globals;
  private final Map<Expr, Integer> locals = new HashMap<>();

  private Path baseDir;
  private final Map<Path, LoxModule> modulesCache = new HashMap<>();
  private final java.util.Set<Path> loading = new HashSet<>();

  // private static Object uniInit = new Object();

  public Interpreter(Path baseDir) {
    this.baseDir = baseDir.toAbsolutePath().normalize();
    defineFFI(globals);
  }

  private void defineFFI(Environment env) {
    env.define(
        "clock",
        new LoxCallable() {

          @Override
          public Object call(Interpreter interpreter, List<Object> arguments) {
            return (double) System.currentTimeMillis() / 1000.0;
          }

          @Override
          public int arity() {
            return 0;
          }

          @Override
          public String toString() {
            return "<native fn>";
          }
        });

    env.define("read", new ReadCli());
    env.define("printRead", new PrintRead());

    env.define("toNumber", new ToNumber());
    env.define("fileLoader", new FileNative(baseDir));

    env.define("Array", new LoxArrayFunction());
  }

  void interpret(List<Stmt> statements) {
    try {
      for (Stmt statement : statements) {
        execute(statement);
      }
    } catch (RuntimeError error) {
      Lox.runtimeError(error);
    } catch (ParseDoubleException | NativeFileException error) {
      System.out.println(error.getMessage());
    }
  }

  @Override
  public Object visitBinaryExpr(Binary expr) {
    Object left = evaluate(expr.left);
    Object right = evaluate(expr.right);

    switch (expr.operator.type) {
      case TokenType.MINUS:
        checkNumberOperands(expr.operator, left, right);
        return (double) left - (double) right;
      case TokenType.SLASH:
        checkNumberOperands(expr.operator, left, right);
        checkDivideByZero(expr.operator, right);
        return (double) left / (double) right;
      case TokenType.STAR:
        checkNumberOperands(expr.operator, left, right);
        return (double) left * (double) right;
      case TokenType.MODULO:
        checkNumberOperands(expr.operator, left, right);
        checkDivideByZero(expr.operator, right);
        return (double) left % (double) right;
      case TokenType.PLUS:
        if (left instanceof Double && right instanceof Double) {
          return (double) left + (double) right;
        }
        if (left instanceof String && right instanceof String) {
          return (String) left + (String) right;
        }
        if (left instanceof String && right instanceof Double) {
          return (String) left + removeDot0(Double.toString((double) right));
        }
        if (left instanceof Double && right instanceof String) {
          return removeDot0(Double.toString((double) left)) + (String) right;
        }
        throw new RuntimeError(expr.operator, "Operands must be two numbers or two strings.");
      case TokenType.GREATER:
        checkNumberOperands(expr.operator, left, right);
        return (double) left > (double) right;
      case TokenType.GREATER_EQUAL:
        checkNumberOperands(expr.operator, left, right);
        return (double) left >= (double) right;
      case TokenType.LESS:
        checkNumberOperands(expr.operator, left, right);
        return (double) left < (double) right;
      case TokenType.LESS_EQUAL:
        checkNumberOperands(expr.operator, left, right);
        return (double) left <= (double) right;
      case TokenType.BANG_EQUAL:
        return !isEqual(left, right);
      case TokenType.EQUAL_EQUAL:
        return isEqual(left, right);
      case TokenType.COMMA:
        return right;
    }

    return null;
  }

  @Override
  public Object visitGroupingExpr(Grouping expr) {
    return evaluate(expr.expression);
  }

  @Override
  public Object visitLiteralExpr(Literal expr) {
    return expr.value;
  }

  @Override
  public Object visitUnaryExpr(Unary expr) {
    Object right = evaluate(expr.right);

    switch (expr.operator.type) {
      case TokenType.BANG:
        return !isTruthy(right);
      case TokenType.MINUS:
        checkNumberOperand(expr.operator, right);
        return -(double) right;
    }

    // Unreachable
    return null;
  }

  @Override
  public Object visitTernaryExpr(Ternary expr) {
    Object question = evaluate(expr.question);

    if (isTruthy(question)) return evaluate(expr.left);
    return evaluate(expr.right);
  }

  private Object evaluate(Expr expr) {
    return expr.accept(this);
  }

  private void execute(Stmt stmt) {
    stmt.accept(this);
  }

  void resolve(Expr expr, int depth) {
    locals.put(expr, depth);
  }

  private boolean isTruthy(Object object) {
    if (object == null) return false;
    if (object instanceof Boolean) return (Boolean) object;
    return true;
  }

  private boolean isEqual(Object a, Object b) {
    if (a == null && b == null) return true;
    if (a == null) return false;
    return a.equals(b);
  }

  private void checkNumberOperand(Token operator, Object operand) {
    if (operand instanceof Double) return;
    throw new RuntimeError(operator, "Operand must be a number.");
  }

  private void checkNumberOperands(Token operator, Object left, Object right) {
    if (left instanceof Double && right instanceof Double) return;
    throw new RuntimeError(operator, "Operands must be numbers.");
  }

  private String stringify(Object object) {
    if (object == null) return "nil";

    if (object instanceof Double) {
      String text = object.toString();
      if (text.endsWith(".0")) {
        text = text.substring(0, text.length() - 2);
      }
      return text;
    }

    return object.toString();
  }

  private String removeDot0(String text) {
    if (text.endsWith(".0")) {
      text = text.substring(0, text.length() - 2);
    }
    return text;
  }

  private void checkDivideByZero(Token operator, Object operand) {
    if ((double) operand != 0) return;
    throw new RuntimeError(operator, "You can't divide by 0");
  }

  @Override
  public Void visitExpressionStmt(Expression stmt) {
    evaluate(stmt.expression);
    return null;
  }

  @Override
  public Void visitPrintStmt(Print stmt) {
    Object value = evaluate(stmt.expression);
    System.out.println(stringify(value));
    return null;
  }

  @Override
  public Void visitVarStmt(Var stmt) {
    Object value = null; // uniInit
    if (stmt.initializer != null) {
      value = evaluate(stmt.initializer);
    }
    environment.define(stmt.name.lexeme, value);
    return null;
  }

  @Override
  public Object visitVariableExpr(Variable expr) {
    return lookUpVariable(expr.name, expr);
  }

  public Object lookUpVariable(Token name, Expr expr) {
    Integer distance = locals.get(expr);
    if (distance != null) {
      return environment.getAt(distance, name.lexeme);
    } else {
      return globals.get(name);
    }
  }

  @Override
  public Object visitAssignExpr(Assign expr) {
    Object value = evaluate(expr.value);
    Integer distance = locals.get(expr);
    if (distance != null) {
      environment.assignAt(distance, expr.name, value);
    } else {
      globals.assign(expr.name, value);
    }
    return value;
  }

  @Override
  public Object visitPostFixExpr(PostFix expr) {
    Object value = evaluate(expr.expression);
    checkNumberOperand(expr.name, value);

    double inc = 1;
    if (expr.operator.type == TokenType.MINUS_MINUS) inc = -1;
    Integer distance = locals.get(expr);

    if (environment.get(expr.name) instanceof LoxArray) {

      LoxArray array = (LoxArray) environment.get(expr.name);
      Object prevValue =
          ((LoxCallable)
                  array.get(new Token(expr.name.type, "get", null, expr.name.line, expr.name.file)))
              .call(this, List.of(value));
      ((LoxCallable)
              array.get(new Token(expr.name.type, "set", null, expr.name.line, expr.name.file)))
          .call(this, List.of(value, (double) prevValue + inc));
      return prevValue;
    }
    if (distance != null) {
      environment.assignAt(distance, expr.name, (double) value + inc);
    } else {
      globals.assign(expr.name, (double) value + inc);
    }
    return value;
  }

  @Override
  public Object visitPreFixExpr(PreFix expr) {
    Object value = evaluate(expr.expression);
    checkNumberOperand(expr.name, value);
    double inc = 1;
    if (expr.operator.type == TokenType.MINUS_MINUS) inc = -1;
    Integer distance = locals.get(expr);

    if (environment.get(expr.name) instanceof LoxArray) {

      LoxArray array = (LoxArray) environment.get(expr.name);
      Object prevValue =
          ((LoxCallable)
                  array.get(new Token(expr.name.type, "get", null, expr.name.line, expr.name.file)))
              .call(this, List.of(value));
      ((LoxCallable)
              array.get(new Token(expr.name.type, "set", null, expr.name.line, expr.name.file)))
          .call(this, List.of(value, (double) prevValue + inc));
      return (double) prevValue + inc;
    }

    if (distance != null) {
      environment.assignAt(distance, expr.name, (double) value + inc);
    } else {
      globals.assign(expr.name, (double) value + inc);
    }
    return (double) value + inc;
  }

  @Override
  public Void visitBlockStmt(Block stmt) {
    executeBlock(stmt.statements, new Environment(environment), globals);
    return null;
  }

  void executeBlock(List<Stmt> statements, Environment environment, Environment globals) {
    Environment previous = this.environment;
    Environment previousGlobals = this.globals;
    try {
      this.environment = environment;
      this.globals = globals;
      for (Stmt statement : statements) {
        execute(statement);
      }
    } finally {
      this.environment = previous;
      this.globals = previousGlobals;
    }
  }

  @Override
  public Void visitIfStmt(If stmt) {
    if (isTruthy(evaluate(stmt.condition))) {
      execute(stmt.thenBranch);
    } else if (stmt.elseBranch != null) {
      execute(stmt.elseBranch);
    }
    return null;
  }

  @Override
  public Object visitLogicalExpr(Logical expr) {
    Object left = evaluate(expr.left);

    if (expr.operator.type == TokenType.OR) {
      if (isTruthy(left)) return left;
    } else {
      if (!isTruthy(left)) return left;
    }

    return evaluate(expr.right);
  }

  @Override
  public Void visitWhileStmt(While stmt) {
    try {
      while (isTruthy(evaluate(stmt.condition))) {
        execute(stmt.body);
      }
    } catch (BreakException e) {
    }

    return null;
  }

  @Override
  public Void visitBreakStmt(Break stmt) {
    throw new BreakException();
  }

  @Override
  public Object visitCallExpr(Call expr) {
    Object callee = evaluate(expr.calle);
    List<Object> arguments = new ArrayList<>();
    for (Expr argument : expr.arguments) {
      arguments.add(evaluate(argument));
    }

    if (!(callee instanceof LoxCallable)) {
      throw new RuntimeError(expr.paren, "Can only call functions classes.");
    }

    LoxCallable function = (LoxCallable) callee;

    if (arguments.size() != function.arity()) {
      throw new RuntimeError(
          expr.paren,
          "Expected " + function.arity() + " arguments but got " + arguments.size() + ".");
    }
    return function.call(this, arguments);
  }

  @Override
  public Void visitDoStmt(Do stmt) {
    try {
      do {
        execute(stmt.body);
      } while (isTruthy(evaluate(stmt.condition)));
    } catch (BreakException e) {
    }
    return null;
  }

  @Override
  public Void visitFunctionStmt(Function stmt) {
    LoxFunction function = new LoxFunction(stmt.name.lexeme, stmt.function, environment, false);
    environment.define(stmt.name.lexeme, function);
    return null;
  }

  @Override
  public Void visitReturnStmt(Stmt.Return stmt) {

    Object value = null;
    if (stmt.value != null) value = evaluate(stmt.value);
    throw new Return(value);
  }

  @Override
  public Object visitFunctionExpr(Expr.Function expr) {
    return new LoxFunction(null, expr, environment, false);
  }

  @Override
  public Void visitClassStmt(Class stmt) {
    Object superclass = null;
    Object metaSuperclass = null;
    Environment prevEnv = null;
    if (stmt.superclass != null) {
      superclass = evaluate(stmt.superclass);
      metaSuperclass = ((LoxClass) superclass).klass;
      if (!(superclass instanceof LoxClass)) {
        throw new RuntimeError(stmt.superclass.name, "Superclass must be a class.");
      }
    }

    environment.define(stmt.name.lexeme, null);
    if (stmt.superclass != null) {
      prevEnv = environment;
      environment = new Environment(environment);
      environment.define("super", metaSuperclass);
    }

    Map<String, LoxFunction> classMethods = new HashMap<>();
    for (Stmt.Function classMethod : stmt.classMethods) {
      LoxFunction function =
          new LoxFunction(classMethod.name.lexeme, classMethod.function, environment, false);
      classMethods.put(classMethod.name.lexeme, function);
    }
    LoxClass metaClass =
        new LoxClass(null, stmt.name.lexeme + " meta", (LoxClass) metaSuperclass, classMethods);
    if (stmt.superclass != null) {
      environment = new Environment(prevEnv);
      environment.define("super", superclass);
    }

    Map<String, LoxFunction> methods = new HashMap<>();
    for (Stmt.Function method : stmt.methods) {
      LoxFunction function =
          new LoxFunction(
              method.name.lexeme, method.function, environment, method.name.lexeme.equals("init"));
      methods.put(method.name.lexeme, function);
    }
    LoxClass klass = new LoxClass(metaClass, stmt.name.lexeme, (LoxClass) superclass, methods);
    if (superclass != null) {
      environment = environment.enclosing;
    }
    environment.assign(stmt.name, klass);
    return null;
  }

  @Override
  public Object visitGetExpr(Get expr) {

    Object object = evaluate(expr.object);
    if (object instanceof LoxModule) {
      return ((LoxModule) object).get(expr.name);
    }
    if (object instanceof LoxInstance) {
      Object result = ((LoxInstance) object).get(expr.name);
      if (result instanceof LoxFunction && ((LoxFunction) result).isGetter()) {
        result = ((LoxFunction) result).call(this, null);
      }
      return result;
    }
    throw new RuntimeError(expr.name, "Only instances have properties");
  }

  @Override
  public Object visitSetExpr(Set expr) {
    Object object = evaluate(expr.object);
    if (!(object instanceof LoxInstance)) {
      throw new RuntimeError(expr.name, "Only instances have fields.");
    }

    Object value = evaluate(expr.value);
    ((LoxInstance) object).set(expr.name, value);
    return null;
  }

  @Override
  public Object visitThisExpr(This expr) {
    return lookUpVariable(expr.keyword, expr);
  }

  @Override
  public Object visitSuperExpr(Super expr) {
    int distance = locals.get(expr);
    LoxClass superclass = (LoxClass) environment.getAt(distance, "super");
    LoxInstance object = (LoxInstance) environment.getAt(distance - 1, "this");
    LoxFunction method = superclass.findMethod(expr.method.lexeme);
    if (method == null) {
      throw new RuntimeError(expr.method, "Undefined propriety '" + expr.method.lexeme + "'.");
    }
    return method.bind(object);
  }

  private Path createPath(List<Token> path) {
    StringBuilder sb = new StringBuilder();
    Path base = baseDir;
    if (path.get(0).lexeme.equals("std")) {
      base = Paths.get(".");
    }
    for (Token module : path) {
      sb.append(module.lexeme).append("/");
    }
    sb.replace(sb.lastIndexOf("/"), sb.length(), ".lox");

    return base.resolve(sb.toString()).toAbsolutePath().normalize();
  }

  @Override
  public Void visitModuleStmt(Module stmt) {
    Path file = createPath(stmt.path);

    LoxModule module = modulesCache.get(file);
    if (module == null) {
      if (loading.contains(file)) {
        throw new RuntimeError(stmt.path.get(0), "Circular import");
      }
      loading.add(file);
      try {
        String source;

        source = Files.readString(file);

        List<Token> tokens = new Scanner(source, file.toString()).scanTokens();
        List<Stmt> statements = new Parser(tokens).parse();
        if (Lox.hadError) {
          throw new RuntimeError(
              stmt.path.get(0), "Syntax error in '" + file.toString() + "' module.");
        }

        new Resolver(this).resolve(statements);
        if (Lox.hadError) {
          throw new RuntimeError(stmt.path.get(0), "Error resolving module.");
        }

        Environment moduleGlobals = new Environment();
        defineFFI(moduleGlobals);
        Path prevBaseDir = baseDir;
        baseDir = file.getParent();

        executeBlock(statements, moduleGlobals, moduleGlobals);
        baseDir = prevBaseDir;

        module = new LoxModule(stmt.alias.lexeme, moduleGlobals);
        modulesCache.put(file, module);
      } catch (IOException e) {
        throw new RuntimeError(
            stmt.path.get(0), "Can't read '" + file.toString() + "' module file.");
      } finally {
        loading.remove(file);
      }
    }
    environment.define(stmt.alias.lexeme, module);
    return null;
  }

  @Override
  public Object visitArrayGetExpr(ArrayGet expr) {
    Object array = evaluate(expr.Object);
    if (array instanceof LoxArray) {
      Object index = evaluate(expr.index);
      Token name = new Token(TokenType.IDENTIFIER, "get", null, expr.name.line, expr.name.file);
      Object result = ((LoxArray) array).get(name);
      return ((LoxCallable) result).call(this, List.of(index));
    }
    throw new RuntimeError(expr.name, "Only arrays can use '[]'.");
  }

  @Override
  public Object visitArraySetExpr(ArraySet expr) {
    Object array = evaluate(expr.Object);
    if (array instanceof LoxArray) {
      Object index = evaluate(expr.index);
      Object value = evaluate(expr.value);
      Token name = new Token(TokenType.IDENTIFIER, "set", null, expr.name.line, expr.name.file);
      Object result = ((LoxArray) array).get(name);
      return ((LoxCallable) result).call(this, List.of(index, value));
    }
    throw new RuntimeError(expr.name, "Only arrays can use '[]'.");
  }

  @Override
  public Object visitArrayExprExpr(ArrayExpr expr) {
    LoxArray array = new LoxArray(expr.elements.size());
    double index = 0;
    for (Expr element : expr.elements) {
      Object value = evaluate(element);
      Token name = new Token(TokenType.IDENTIFIER, "set", null, expr.name.line, expr.name.file);
      Object result = ((LoxArray) array).get(name);
      ((LoxCallable) result).call(this, List.of(index++, value));
    }
    return array;
  }
}
