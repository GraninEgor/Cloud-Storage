package org.example.cloudstorage.core.service;

import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class ZipStreamArchiver {

    @FunctionalInterface
    public interface ObjectStreamLoader {
        InputStream load(String objectPath) throws Exception;
    }

    public InputStream zip(List<String> objectPaths, ObjectStreamLoader loader) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(byteArrayOutputStream)) {
            for (String resourcePath : objectPaths) {
                try (InputStream is = loader.load(resourcePath)) {

                    ZipEntry entry = new ZipEntry(resourcePath);
                    zipOutputStream.putNextEntry(entry);

                    byte[] buffer = new byte[4096];
                    int len;
                    while ((len = is.read(buffer)) > 0) {
                        zipOutputStream.write(buffer, 0, len);
                    }
                    zipOutputStream.closeEntry();
                }
            }
        }
        return new ByteArrayInputStream(byteArrayOutputStream.toByteArray());
    }
}
