package com.example.homeassistantapp.view;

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

/** 눌림 표시는 손을 뗀 뒤에도 잠깐 남으므로, isPressed만으로는 화면 갱신과 사용자 조작을 가르지 못한다. */
public class SwitchUpdateTest {
    @Test
    public void switchesFilteredByPressed_detachListenerBeforeUpdate() throws IOException {
        String path = "src/main/java";
        File root = new File(path).exists() ? new File(path) : new File("app/" + path);
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root.toPath())) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String src = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                int update = src.indexOf(".setChecked(");
                if (!src.contains(".isPressed()") || update < 0) continue;
                int detach = src.lastIndexOf("setOnCheckedChangeListener(null)", update);
                if (detach < 0) offenders.add(p.getFileName().toString());
            }
        }
        assertTrue("리스너를 떼지 않고 갱신: " + offenders, offenders.isEmpty());
    }
}
