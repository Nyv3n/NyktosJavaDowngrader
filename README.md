# NyKtos Java Downgrader

Write code in Java 21 and run it on older Java versions.

The tool converts compiled classes at build time. Language features such as records, sealed types and
pattern switches keep working on the older version. Newer library methods are replaced where that is
possible. What cannot be converted stops the build with the class, method and line.

A Gradle plugin is part of the project.

**Status:** in development. Nothing is released yet.
