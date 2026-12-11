# Jlox
Jlox interpreter written in Java, following the craftinginterpreters book

# Differences from the standard LOX
- Multi-line comments
- Ternary operator `?:`
- Array support
- FFI
  - Read - for read from user
  - printRead - print a text and read from user
  - toNumber - convert a string to number
  - fileLoader - can manage the I/O file (read, write, append)
- postFix and PreFix operators support `++/--`
- Do While support
- break support
- modulo operator support `%`
- Meta methods support (methods of the class itself)
- Modules support `import / as`
- Little math lib standard (you can import it -> `import std.math.math as m`)
- the `std.*` is reserved for the standard library
- `elif` syntactic sugar
- The strings can use `\n`
