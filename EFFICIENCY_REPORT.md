# Efficiency Analysis Report

## Overview
This report documents potential efficiency improvements identified in the java-21-maven-project codebase.

## Issues Found

### 1. Inefficient Stream-based List Construction (HelloCmdTest.java:35-37)

**Location:** `src/test/java/com/felixseifert/java/HelloCmdTest.java`

**Current Code:**
```java
private static List<String> prefaceArgsWithCmd(final String[] args) throws IOException {
    final String cmd = "./hello";
    return Stream.concat(Stream.of(cmd), Arrays.stream(args)).toList();
}
```

**Issue:** This approach creates multiple intermediate Stream objects (`Stream.of(cmd)`, `Arrays.stream(args)`, and the concatenated stream) before converting to a List. Each Stream operation involves object allocation and method dispatch overhead.

**Recommended Fix:** Use a simple ArrayList with pre-allocated capacity:
```java
private static List<String> prefaceArgsWithCmd(final String[] args) {
    final String cmd = "./hello";
    final List<String> result = new ArrayList<>(args.length + 1);
    result.add(cmd);
    Collections.addAll(result, args);
    return result;
}
```

**Impact:** Reduces object allocations and improves performance, especially for larger argument arrays.

---

### 2. Using printf for Simple String Output (Hello.java:10)

**Location:** `src/main/java/com/felixseifert/java/Hello.java`

**Current Code:**
```java
case 1 -> System.out.printf("Hello %s!\n", args[0]);
```

**Issue:** `printf` involves format string parsing at runtime, which adds overhead for simple string interpolation. The JVM optimizes string concatenation very well.

**Recommended Fix:** Use `println` with string concatenation:
```java
case 1 -> System.out.println("Hello " + args[0] + "!");
```

**Impact:** Minor performance improvement by avoiding format string parsing overhead.

---

### 3. Using print with Explicit Newline Instead of println (Hello.java:9)

**Location:** `src/main/java/com/felixseifert/java/Hello.java`

**Current Code:**
```java
case 0 -> System.out.print("Hello World!\n");
```

**Issue:** Using `print()` with an embedded `\n` character is less idiomatic than using `println()`. While the performance difference is negligible, `println()` is the standard approach and may have platform-specific newline handling benefits.

**Recommended Fix:**
```java
case 0 -> System.out.println("Hello World!");
```

**Impact:** Improved code readability and idiomatic Java usage.

---

### 4. Process Error Stream Not Consumed (HelloCmdTest.java:28-33)

**Location:** `src/test/java/com/felixseifert/java/HelloCmdTest.java`

**Current Code:**
```java
protected void callMainWith(final String[] args) throws IOException, InterruptedException {
    final List<String> cmd = prefaceArgsWithCmd(args);
    final Process cmdRun = new ProcessBuilder(cmd).start();
    cmdRun.waitFor();
    output = new String(cmdRun.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
}
```

**Issue:** The error stream (`getErrorStream()`) is not consumed. If the process produces significant error output, the buffer could fill up and cause the process to block, leading to a deadlock. Additionally, the process resources are not explicitly closed.

**Recommended Fix:** Use `ProcessBuilder.redirectErrorStream(true)` or consume both streams, and use try-with-resources:
```java
protected void callMainWith(final String[] args) throws IOException, InterruptedException {
    final List<String> cmd = prefaceArgsWithCmd(args);
    final ProcessBuilder pb = new ProcessBuilder(cmd);
    pb.redirectErrorStream(true);
    final Process cmdRun = pb.start();
    try (var inputStream = cmdRun.getInputStream()) {
        output = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }
    cmdRun.waitFor();
}
```

**Impact:** Prevents potential deadlocks and ensures proper resource cleanup.

---

### 5. ByteArrayOutputStream Not Reset Between Tests (HelloJavaTest.java:11)

**Location:** `src/test/java/com/felixseifert/java/HelloJavaTest.java`

**Current Code:**
```java
private final ByteArrayOutputStream outputStreamCaptor = new ByteArrayOutputStream();
```

**Issue:** The `ByteArrayOutputStream` is created once per test instance. While JUnit 5 creates a new instance for each test method by default, if the test lifecycle were changed to `PER_CLASS`, output from previous tests would accumulate.

**Recommended Fix:** Reset the stream in `setUp()` or create it fresh:
```java
@BeforeEach
public void setUp() {
    outputStreamCaptor.reset();
    System.setOut(new PrintStream(outputStreamCaptor));
}
```

**Impact:** Ensures test isolation regardless of test lifecycle configuration.

---

## Summary

| Issue | Severity | Type | File |
|-------|----------|------|------|
| Stream-based list construction | Medium | Performance | HelloCmdTest.java |
| printf for simple strings | Low | Performance | Hello.java |
| print vs println | Low | Code Style | Hello.java |
| Error stream not consumed | Medium | Correctness/Performance | HelloCmdTest.java |
| ByteArrayOutputStream not reset | Low | Maintainability | HelloJavaTest.java |

## Recommendation

The most impactful fix would be **Issue #1 (Stream-based list construction)** as it demonstrates a clear efficiency improvement pattern that is commonly applicable in Java codebases.
