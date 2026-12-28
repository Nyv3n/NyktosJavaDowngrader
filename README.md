# NyKtos Java Downgrader

Write code in Java 21 and run it on Java 17, 16, 11 or 8.

The tool converts compiled classes when a jar is built. Records, sealed types and pattern switches keep
working on the older version. Library methods the older JDK does not have, such as `List.getFirst()` or
`Stream.toList()`, are replaced by own code inside the jar. What cannot be converted stops the build and
names the class, the method and the line. Nothing has to be installed at run time: the jar contains the
replacements it uses, and only those.

**Status:** early. Version 0.1.0 is the first release.

| Target | For example |
|---|---|
| 17 | Minecraft 1.18 to 1.20.4 |
| 16 | Minecraft 1.17 |
| 11 | Minecraft 1.16.5 on a Java 11 server |
| 8 | Minecraft 1.16.5 and older |

The input is code compiled for Java 21 or older. Newer class files are refused.

## Set up the Gradle plugin

You need a JDK 21 and Gradle 7.6 or newer. Gradle itself can run on an older Java. If Gradle does not find
the JDK 21, add its folder to `org.gradle.java.installations.paths` in `gradle.properties`.

**1.** Load the plugin from the GitHub releases, in `settings.gradle`. This block must be the first one:

```groovy
pluginManagement {
    repositories {
        ivy {
            url = 'https://github.com/Nyv3n/NyktosJavaDowngrader/releases/download'
            patternLayout {
                artifact 'v[revision]/[module]-[revision].[ext]'
            }
            metadataSources {
                artifact()
            }
            content {
                includeModule 'dev.nyven.nyktos.downgrader', 'nyktos-downgrader-gradle-plugin'
            }
        }
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == 'dev.nyven.nyktos.downgrader') {
                useModule("dev.nyven.nyktos.downgrader:nyktos-downgrader-gradle-plugin:$requested.version")
            }
        }
    }
}
```

**2.** Add it to `build.gradle`:

```groovy
plugins {
    id 'java'
    id 'dev.nyven.nyktos.downgrader' version '0.1.0'
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

downgrader {
    target = 16
}
```

`./gradlew build` now writes a jar to `build/libs` that runs on Java 16. Remove `options.release`,
`sourceCompatibility` and `targetCompatibility` if you have them, because the code is compiled for Java 21.

SHA-256 of `nyktos-downgrader-gradle-plugin-0.1.0.jar`:

```
b12c63d28b14a673bc94ca306bed6e102126f5a8caeb4117c0f7d9a2268b0878
```

To use a version that is not released, run `./gradlew :gradle-plugin:publishToMavenLocal` in this repository.
Then `mavenLocal()` in the `repositories` above is enough, without the `ivy` and `resolutionStrategy` blocks.

### Minecraft mods

The jar is converted at the end of the `jar` task. Later tasks, such as `reobfJar` of ForgeGradle or
`remapJar` of Fabric Loom, therefore get the converted jar without further setup. For Forge 1.16.5:

```groovy
plugins {
    id 'net.minecraftforge.gradle' version '6.0.+'
    id 'dev.nyven.nyktos.downgrader' version '0.1.0'
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

minecraft {
    mappings channel: 'official', version: '1.16.5'
}

dependencies {
    minecraft 'net.minecraftforge:forge:1.16.5-36.2.42'
}

downgrader {
    target = 8
    replacementPackage = 'com.example.mymod.jdk'
}
```

- `runClient` and `runServer` start the classes as they were compiled, so they need Java 21. Old mod loaders
  often do not start on it. Test the built jar in a normal client or server.
- Set `compatibilityLevel` in a mixin configuration to the target, for example `JAVA_8`.
- A mod Forge 1.16.5 converted this way was compiled against the real game and its classes were loaded on
  Java 8. A complete build with ForgeGradle or Loom, and a start of the game, have not been tested yet.

### Settings

| Setting | Meaning | Default |
|---|---|---|
| `target` | Java version the jar runs on: 8, 11, 16 or 17 | none |
| `separateTargets` | Several versions, for example `[8, 16]`. Used instead of `target`. | none |
| `replacementPackage` | Package for the replacements. It must belong to this jar alone. | `<group>.<project>.jdk` |
| `jarTask` | Task whose jar is converted, for example `'shadowJar'` | `'jar'` |
| `virtualThreadsAsPlatformThreads` | Runs virtual threads as ordinary threads instead of refusing them | `false` |
| `sharedReplacements` | Another converted jar whose replacement types are used | none |
| `classPath` | Libraries the jar uses | compile and runtime class path |
| `launcher` | The JDK 21 that runs the tool | toolchain of Gradle |

With `separateTargets` the normal jar stays as it is. For each version there is a task such as
`downgradeJava16` and a file such as `mymod-1.0-java16.jar`. `build` runs all of them.

To convert any other jar, register a `dev.nyven.nyktos.downgrader.gradle.DowngradeJar` task.

### A library and mods that use it

Compile the mod against the original jar of the library, and run both converted to the same target. The
compiler needs the information about records and sealed types that the converted jar no longer has.

If types such as `HexFormat` are passed between the two, they must share them. In the mod:

```groovy
downgrader {
    target = 16
    sharedReplacements = file('libs/library-java16.jar')
}
```

## Command line

```
./gradlew :cli:installDist
cli/build/install/downgrader/bin/downgrader --target 16 --input mod.jar --output mod-java16.jar --class-path library.jar --package com.example.mymod.jdk
```

It runs on Java 21. The exit code is 0 if the jar was written, 1 if it cannot be converted and 2 for wrong
arguments or file errors. `--help` lists all options.

## From Java

```java
DowngradeResult result = Downgrader.builder()
        .input(Path.of("mod.jar"))
        .output(Path.of("mod-java16.jar"))
        .target(JavaTarget.JAVA_16)
        .classPath(List.of(Path.of("library.jar")))
        .replacementPackage("com.example.mymod.jdk")
        .build()
        .run();
result.problems().forEach(System.out::println);
```

If there is a problem, nothing is written.

## What is converted

**Language:** records, sealed types, pattern switches with guards and `case null`, record patterns, enum
switches, text blocks, `var`, switch expressions, `instanceof` patterns, private access between nested
classes, string concatenation. `isRecord()`, `getRecordComponents()`, `isSealed()` and
`getPermittedSubclasses()` work for converted classes.

**Library:** everything in the `java.*` packages of the module `java.base` was compared with the older
versions. Each new class or method is replaced or refused with a reason:

| Target | Replaced | Only with an option | Refused |
|---|---|---|---|
| 17 | 195 | 3 | 103 |
| 16 | 243 | 3 | 131 |
| 11 | 361 | 3 | 270 |
| 8 | 756 | 3 | 602 |

The replaced ones include the sequenced collections, `List.of` and similar, new stream and collector
methods, `String`, `Math`, `Objects`, `Optional`, `Files`, `HexFormat`, `InputStream`, `CompletableFuture`
and `ExecutorService.close`. The complete list for a version:

```
downgrader --list-support 16
```

**Refused:** foreign memory, `ScopedValue`, `StructuredTaskScope`, string templates and other preview
features, most of `java.lang.invoke`, `java.lang.module`, new security and network features, and everything
outside `java.base` that the target does not have, such as `java.net.http` on Java 8.

A refused call looks like this:

```
mymod-1.0.jar cannot be converted to Java 16:
com.example.Bad.run(Bad.java:3): java.lang.Thread.startVirtualThread(Runnable) needs Java 21: virtual threads are refused by default, an option replaces them by ordinary threads
```

## Known limits

- Names used as text are not found, for example `getMethod("getFirst")`.
- `SequencedCollection`, `SequencedSet` and `SequencedMap` become `Collection`, `Set` and `Map`. A cast or
  `instanceof` with them cannot be as strict as on Java 21. A class cannot implement them.
- Types that are replaced, such as `HexFormat`, cannot be in public or protected signatures of the jar,
  except with `sharedReplacements`.
- `LinkedHashSet` and `LinkedHashMap` have to walk through all elements to find the last one.
- `nextGaussian(mean, deviation)` and `nextExponential()` of a random generator give other values than on
  Java 21, with the same distribution.
- On Java 8 the loggers of `System.getLogger` always write to `java.util.logging`.
- A serialized method reference cannot be read again if it points to a replaced method, or on Java 11 to a
  private member of another nested class. A lambda works.
- Serialized records are written as ordinary classes and do not fit to the ones of the original.
- `strictfp` semantics of Java 17 are not enforced on older versions.
- On Java 8 a `StringBuilder` cannot be sorted or used as a key of a sorted map.
- Signed jars are refused. A jar inside the jar is refused if it is too new. Convert it first.
- Gradle publishes a converted jar with the information that it needs Java 21, because the project does.

## Build

```
./gradlew build
```

It needs a JDK 21. The modules are `core` (the conversion), `runtime` (the replacements), `cli` and
`gradle-plugin`. The only dependency is [ASM](https://asm.ow2.io), and it never gets into a converted jar.

## Licence

[Apache License 2.0](LICENSE), with one [additional permission](LICENSE-EXCEPTION.txt): the code that the
downgrader copies or writes into a converted jar may be used without any conditions. You can ship converted jars
under any licence and do not have to mention this tool.

The plugin contains [ASM](https://asm.ow2.io) under its own BSD licence, see
[ASM-LICENSE.txt](gradle-plugin/src/tool/META-INF/ASM-LICENSE.txt). ASM never gets into a converted jar.
