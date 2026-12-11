package tool;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.List;

public class GenerateAst {
  public static void main(String[] args)
      throws FileNotFoundException, UnsupportedEncodingException {
    if (args.length != 1) {
      System.out.println("Usage: generate_ast <output directory>");
      System.exit(64);
    }
    String outputDir = args[0];
    defineAst(
        outputDir,
        "Expr",
        Arrays.asList(
            "Assign : Token name, Expr value",
            "Binary : Expr left, Token operator, Expr right",
            "Grouping : Expr expression",
            "Literal: Object value",
            "Unary: Token operator, Expr right",
            "Ternary: Expr question, Expr left, Expr right",
            "Logical : Expr left, Token operator, Expr right",
            "Variable: Token name",
            "PostFix: Token name, Expr expression, Token operator",
            "PreFix: Token name, Expr expression, Token operator",
        	"Call : Expr calle, Token paren, List<Expr> arguments",
        	"Get : Expr object, Token name",
        	"Set: Expr object, Token name, Expr value",
        	"Function: List<Token> params," + " List<Stmt> body",
        	"This: Token keyword",
        	"Super: Token keyword, Token method",
        	"ArrayGet: Expr Object, Token name, Expr index",
        	"ArraySet: Expr Object, Token name, Expr index, Expr value",
        	"ArrayExpr: Token name, List<Expr> elements"
        ));
    defineAst(
        outputDir,
        "Stmt",
        Arrays.asList(
            "Block : List<Stmt> statements",
            "Expression : Expr expression",
            "Print : Expr expression",
            "Var : Token name, Expr initializer",
            "If : Expr condition, Stmt thenBranch, Stmt elseBranch",
            "While : Expr condition, Stmt body",
            "Break : ",
            "Do: Stmt body, Expr condition",
            "Function : Token name, Expr.Function function",
            "Return: Token keyword, Expr value",
            "Class : Token name, Expr.Variable superclass, List<Stmt.Function> methods, List<Stmt.Function> classMethods",
            "Module: Token keyword, List<Token> path, Token alias"
            ));
  }

    private static void defineAst(String outputDir, String baseName, List<String> types) throws FileNotFoundException, UnsupportedEncodingException {
    	String path = outputDir + "/" + baseName + ".java";
    	PrintWriter writer = new PrintWriter(path, "UTF-8");
    	
    	writer.println("package jlox;");
    	writer.println();
    	writer.println("import java.util.List;");
    	writer.println();
    	writer.println("public abstract class " + baseName + " {");
    	
    	defineVisitor(writer, baseName, types);
    	
    	for(String type : types) {
    		String className = type.split(":")[0].trim();
    		String fields = type.split(":")[1].trim();
    		defineType(writer, baseName ,className, fields);
    	}
    	
    	writer.println();
    	writer.println("  abstract <R> R accept(Visitor<R> visitor);");
    	
    	writer.println("}");
    	writer.close();
    
  }

    private static void defineVisitor(PrintWriter writer, String baseName, List<String> types) {
    	writer.println("  interface Visitor<R> {");
    	
    	for(String type : types) {
    		String typeName = type.split(":")[0].trim();
    		writer.println("    R visit" + typeName + baseName + "(" + 
    						typeName + " " + baseName.toLowerCase() + ");");
    	}
    	
    	writer.println("  }");
    
  }

    private static void defineType(PrintWriter writer, String baseName ,String className, String fieldList) {
    	writer.println("  static class " + className + " extends " + baseName + " {");
    	
    	// constructor
    	writer.println("    " + className + "(" + fieldList + ") {");
    	
    	// store parameters in fields
    	String[] fields;
    	if(fieldList.isEmpty()) {
    		fields = new String[0];
    	}
    	else {
    		fields = fieldList.split(", ");
    	}
 
    	for(String field : fields) {
    		String name = field.split(" ")[1];
    		writer.println("      this." + name + " = " + name + ";");
    	}
    	writer.println("    }");
    	
    	// Visitor pattern.
    	writer.println();
    	writer.println("    @Override");
    	writer.println("    <R> R accept(Visitor<R> visitor) {");
    	writer.println("    return visitor.visit" + className + baseName + "(this);");
    	writer.println("    }");
    	
    	// fields
    	writer.println();
    	for(String field : fields) {
    		writer.println("    final " + field + ";");
    	}
    	
    	writer.println("  }");
    
  }
}
