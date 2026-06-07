# gradle-prac

A Gradle 9 multi-project that reproduces how a Groovy AST-transformation decorator
(`@Delegate`) **fails to delegate private methods**.

> **Bottom line first:** this is not a "bug to be fixed" but **intended behavior**.
> Per the docs, `@Delegate` delegates *only public instance methods*; private methods
> are deliberately excluded. The behavior is identical across Groovy 4.0.0 ~ 5.0.0
> (only the error message wording differs) and is unrelated to the Gradle version.

## What it reproduces

```groovy
class JavadocRenderer {
    String render(String c) { renderHeader(c) + renderBody(c) }   // public
    private String renderHeader(String c) { "<h1>${c}</h1>\n" }   // private
    private String renderBody(String c)   { "<p>${c}</p>\n" }     // private
}

class LoggingJavadocDecorator {
    @Delegate JavadocRenderer renderer = new JavadocRenderer()
}

def d = new LoggingJavadocDecorator()
d.render('Calculator')        // OK   -> public, so @Delegate generates a delegating method
d.renderHeader('Calculator')  // FAIL -> private, not delegated -> MissingMethodException
```

The point is not *"because it's private"* but that it fails **when a method called
directly through the decorator is private**. `renderBody` is also private, but it is
only called from inside `render()` (an in-class private call), so it causes no problem.

## Project layout

```
gradle-prac/
├── settings.gradle
├── build.gradle                 # root: runAll command
├── decorator-simple/            # inline @Delegate (pinned to bundled Groovy 4.0.28)
│   └── build.gradle
└── decorator-versioned/         # source-based @Delegate (Groovy version selectable)
    ├── build.gradle             # downloads 4.x/5.x via -PgroovyVersion
    └── src/main/groovy/
        ├── JavadocRenderer.groovy
        ├── LoggingJavadocDecorator.groovy
        └── Main.groovy
```

### The two subprojects compared

| | `decorator-simple` | `decorator-versioned` |
|---|---|---|
| Code location | inline in `build.gradle` | `src/main/groovy` |
| Compiling Groovy | **pinned to 4.0.28** (Gradle bundled) | **selectable via `-PgroovyVersion`** (downloaded from mavenCentral) |
| Version switching | not possible (build scripts always compile with the bundled Groovy) | possible |
| Reproduction result | private not delegated -> fails | private not delegated -> fails (identical across versions) |

## How to run

> Both subprojects **end in `BUILD FAILED` on purpose** (reproducing the bug is the goal).

### Run individually

```bash
gradle :decorator-simple:generateJavadoc
gradle :decorator-versioned:generateJavadoc                       # Groovy 4.0.28 (default)
gradle :decorator-versioned:generateJavadoc -PgroovyVersion=5.0.0 # Groovy 5.0.0
gradle :decorator-versioned:whichGroovy -PgroovyVersion=4.0.15    # check the resolved version
```

### Run both (root command)

Both fail, so running both at once requires `--continue`.

```bash
gradle runAll --continue
gradle runAll --continue -PgroovyVersion=5.0.0   # versioned with Groovy 5
```

## Expected output

Example run of `decorator-versioned` (`-PgroovyVersion=5.0.0`):

```
[decorator-versioned] Groovy runtime: 5.0.0
=== public render() via decorator ===
<h1>Calculator</h1>
<p>Generated docs for Calculator</p>
=== private renderHeader() via decorator ===
Exception in thread "main" groovy.lang.MissingMethodException:
  No signature of method: renderHeader for class: LoggingJavadocDecorator ...
BUILD FAILED
```

Error-message differences by version:

| Groovy | Message |
|---|---|
| 4.0.x | `No signature of method: LoggingJavadocDecorator.renderHeader()` |
| 5.0.0 | `No signature of method: renderHeader for class: LoggingJavadocDecorator` |

## Turning the failure into a pass to verify the trigger

If you change `renderHeader` in `JavadocRenderer` from `private` to public,
`@Delegate` generates a delegating method and `decorator.renderHeader(...)` succeeds.
This confirms the trigger is "the access modifier of the method called through the decorator."

## Environment notes

- **Gradle 9.2** (bundled Groovy 4.0.28)
- **JDK toolchain pinned to 17** — even if the system JDK is 25, compile/run happens on 17.
  Groovy 4/5 cannot yet parse JDK 25 bytecode (class file major version 69), so without the
  toolchain compilation breaks with `Unsupported class file major version 69`.
  (The inline code in `decorator-simple` is a build script compiled via Gradle's internal
  path, so it works regardless of the toolchain.)
- **Gradle 9 change note**: the JUnit Platform launcher is no longer added automatically,
  so if you add tests you need `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'`.
