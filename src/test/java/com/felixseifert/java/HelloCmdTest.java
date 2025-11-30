package com.felixseifert.java;

import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;

public class HelloCmdTest extends AbstractHelloTest {

  private String output;

  @BeforeAll
  static void beforeAll() throws IOException, InterruptedException {
    assumeFalse(isOsWindows()); // Do not run cmd tests on Windows
    final Process build = new ProcessBuilder("make", "build").start();
    build.waitFor();
  }

  private static boolean isOsWindows() {
    return System.getProperty("os.name").toLowerCase().contains("windows");
  }

  @Override
  protected void callMainWith(final String[] args) throws IOException, InterruptedException {
    final List<String> cmd = prefaceArgsWithCmd(args);
    final Process cmdRun = new ProcessBuilder(cmd).start();
    cmdRun.waitFor();
    output = new String(cmdRun.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
  }

  private static List<String> prefaceArgsWithCmd(final String[] args) {
    final String cmd = "./hello";
    final List<String> result = new ArrayList<>(args.length + 1);
    result.add(cmd);
    Collections.addAll(result, args);
    return result;
  }

  @Override
  protected String getOutput() {
    return output;
  }
}
