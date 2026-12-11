package org.example.cloudstorage.core.service;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ZipStreamArchiverTest {

    private final ZipStreamArchiver zipStreamArchiver = new ZipStreamArchiver();

    @Test
    void zipCreatesEntryForEachPathWithLoaderContent() throws Exception {
        List<String> paths = List.of("user-test-files/a.txt", "user-test-files/docs/b.txt");

        InputStream zip = zipStreamArchiver.zip(paths,
                path -> new ByteArrayInputStream(("content-of-" + path).getBytes(StandardCharsets.UTF_8)));

        List<String> names = new ArrayList<>();
        List<String> contents = new ArrayList<>();
        try (ZipInputStream zipInputStream = new ZipInputStream(zip)) {
            ZipEntry entry;
            while ((entry = zipInputStream.getNextEntry()) != null) {
                names.add(entry.getName());
                contents.add(new String(zipInputStream.readAllBytes(), StandardCharsets.UTF_8));
            }
        }

        assertEquals(List.of("user-test-files/a.txt", "user-test-files/docs/b.txt"), names);
        assertEquals(List.of(
                "content-of-user-test-files/a.txt",
                "content-of-user-test-files/docs/b.txt"), contents);
    }

    @Test
    void zipOfEmptyPathListProducesEmptyArchive() throws Exception {
        InputStream zip = zipStreamArchiver.zip(List.of(),
                path -> new ByteArrayInputStream(new byte[0]));

        try (ZipInputStream zipInputStream = new ZipInputStream(zip)) {
            assertNull(zipInputStream.getNextEntry());
        }
    }

    @Test
    void zipPreservesBinaryContent() throws Exception {
        byte[] bytes = new byte[100_000];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) i;
        }

        InputStream zip = zipStreamArchiver.zip(List.of("user-test-files/big.bin"),
                path -> new ByteArrayInputStream(bytes));

        try (ZipInputStream zipInputStream = new ZipInputStream(zip)) {
            zipInputStream.getNextEntry();
            assertEquals(bytes.length, zipInputStream.readAllBytes().length);
        }
    }
}
