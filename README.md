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

# Install
You can install the interpreter [here](https://github.com/Antonino0704/Jlox/releases)

Alternatively, you can compile it yourself
## Requirements
![Static Badge](https://img.shields.io/badge/25-java?logo=data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAMAAAAoLQ9TAAAAh1BMVEXe5uzAztqxwtHc4OT09PT19fXw8PCqu8rn5+f8/Pzs0Lf6+vrnrXrleiugscLk5OT39/fs7OzkcR7lx6zh4eHhr4LhZRLhpW+Vp7fd3d3gYA6Knq3W1tbbbhzXoW1cepV6jZ6EmKdIZoJWc4vQ0NB8kJ6otb3Ly8twhZV1jqW5vcK9yM9ofY52NCXaAAAAr0lEQVR4AU3KhUIDMQwA0BwrWWftZWQSLrDq/P+/jxPsVaIAzcs/TV/PzOsI+2dmDcztYoTLVf/bed9YDXC9MX3oG863PVpv6c20rXfg2BiDuz0ftmgMOzgKItKe9nsiRDn2DSKyG3m3Vpj6RqfWq+rHp8opiHYQ1XNKub8dp1Ai1MIi554rJYVLhXAR0Zz6DU1BLwGCsmqZMGuAq7K7nSbe6hXqnf/4e4VHfP4TH1/dVRTdLcfq+gAAAABJRU5ErkJggg==&label=Java&labelColor=white&color=gray)
