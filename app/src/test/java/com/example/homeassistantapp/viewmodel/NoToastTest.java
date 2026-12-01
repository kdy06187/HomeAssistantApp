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
import java.util.stream.Stream;

/** 2초 만에 사라지는 Toast가 다시 생기지 않는지. 안내는 Notice → Snackbar 한 통로로 보낸다. */
public class NoToastTest {
    @Test
    public void noToastInMainSources() throws IOException {
        String path = "src/main/java";
        File root = new File(path).exists() ? new File(path) : new File("app/" + path);
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.toPath())) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String src = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                if (src.contains("Toast.makeText") || src.contains("android.widget.Toast")) offenders.add(p.getFileName().toString());
            }
        }
        assertTrue("Toast 사용: " + offenders, offenders.isEmpty());
    }
}
