package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** 화면 문구 말투를 "…어요"로 맞춘다. Java 문자열과 레이아웃 글자에 "…니다"가 다시 생기지 않는지(주석은 보지 않음). */
public class PoliteToneTest {
    private static final Pattern JAVA_STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern XML_TEXT = Pattern.compile("android:(?:text|hint|contentDescription)=\"([^\"]*)\"");

    private static File dir(String path) {
        return new File(path).exists() ? new File(path) : new File("app/" + path);
    }

    private static List<String> offenders(String root, String ext, Pattern pattern) throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(dir(root).toPath())) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(ext))::iterator) {
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    String code = line.trim();
                    if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) continue;
                    Matcher m = pattern.matcher(line);
                    while (m.find()) {
                        if (m.group(1).contains("니다")) found.add(p.getFileName() + ": " + m.group(1));
                    }
                }
            }
        }
        return found;
    }

    @Test
    public void javaStringsArePolite() throws IOException {
        List<String> found = offenders("src/main/java", ".java", JAVA_STRING);
        assertTrue(found.toString(), found.isEmpty());
    }

    @Test
    public void layoutTextsArePolite() throws IOException {
        List<String> found = offenders("src/main/res", ".xml", XML_TEXT);
        assertTrue(found.toString(), found.isEmpty());
    }
}
