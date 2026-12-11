package jlox;

public class LoxModule {
  final String name;
  final Environment environment;

  public LoxModule(String name, Environment environment) {
    this.name = name;
    this.environment = environment;
  }

  Object get(Token member) {
    return environment.get(member);
  }

  @Override
  public String toString() {
    return "<module " + name + ">";
  }
}
