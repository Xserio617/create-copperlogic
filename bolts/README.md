# Copperlogic bolts

Libraries for **Wrench**, the programming language of [Create: Copperlogic](https://github.com/Xserio617/create-copperlogic).
In the game, open the program of a processor, go to the page **Libraries** and write:

```
rpm search
rpm bolt xserio/screen
```

Then use it in a program:

```
import "xserio/screen"
screen.clear
screen.bar 30, 100, 20
```

## Add your own

1. Put the program in `your-name/library/1.0.wrench`. The first line is a comment that says what it does.
   Outside of blocks only `define`, `list`, `table`, `big` and first values such as `x = 5` may stand. A library can not import another one.
2. Add a line to `index.txt`: `your-name/library 1.0 <sha256 of the file> What it does`.
3. Open a pull request.

A version never changes once it is here. For a change, add a file with a new version and a new line.
