# Java and Gradle compatibility

|                                                | Version                                                       |
|------------------------------------------------|---------------------------------------------------------------|
| Gradle                                         | 9.9.4, pinned in `gradle/wrapper/gradle-wrapper.properties`   |
| Java for building and testing the toolkit      | `toolkitJavaVersion` in `gradle.properties`, currently **21** |
| Java that consumers run Gradle on              | that version or later                                         |
| Java that consumers compile their own code for | their choice, through `java.toolchain`                        |

## Change the Java version

`toolkitJavaVersion` is the only setting. Every module is compiled and tested with it:

```properties
# gradle.properties
toolkitJavaVersion=25
```

Or for a single build, without changing a file:

```bash
./gradlew build -PtoolkitJavaVersion=25
```

Gradle finds an installed JDK of that version by itself, so `JAVA_HOME` may point to another one.
`./gradlew -q javaToolchains`
lists the JDKs it can find.

- **Raising it** shuts out consumers who run Gradle on an older JDK, so treat it as a breaking change.
- **Lowering it** below 21 does not work today: the toolkit uses Java 21 features, and Checkstyle 14 needs Java 21.

After a change, update the version in the table above.
