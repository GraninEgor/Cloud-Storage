package org.example.cloudstorage.core.service.implementation;

import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.InsufficientDataException;
import io.minio.messages.ErrorResponse;
import io.minio.messages.Item;
import org.example.cloudstorage.core.database.entity.User;
import org.example.cloudstorage.core.exception.ObjectNotFoundException;
import org.example.cloudstorage.core.exception.StorageAccessException;
import org.example.cloudstorage.core.mapper.ResourceMapper;
import org.example.cloudstorage.core.security.CurrentUserProvider;
import org.example.cloudstorage.core.security.CustomUserDetails;
import org.example.cloudstorage.core.service.ZipStreamArchiver;
import org.example.cloudstorage.core.util.StoragePathResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultResourceServiceTest {

    private final MinioClient minioClient = mock(MinioClient.class);
    private final ResourceMapper resourceMapper = mock(ResourceMapper.class);

    private final DefaultResourceService service =
            new DefaultResourceService(minioClient, resourceMapper,
                    new StoragePathResolver(new CurrentUserProvider()),
                    new ZipStreamArchiver());

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "BUCKET_NAME", "user-files");
        authenticateAs("test");
    }

    private void authenticateAs(String username) {
        User user = User.builder().username(username).build();
        CustomUserDetails principal = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }

    private ErrorResponseException errorResponse(String code, String message) {
        ErrorResponse response = mock(ErrorResponse.class);
        when(response.code()).thenReturn(code);
        when(response.message()).thenReturn(message);
        return new ErrorResponseException(response, null, "Not Found");
    }

    private GetObjectResponse streamResponse(String content) throws Exception {
        GetObjectResponse resp = mock(GetObjectResponse.class);
        ByteArrayInputStream in = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        when(resp.read(any(byte[].class), any(int.class), any(int.class)))
                .thenAnswer(inv -> in.read(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        return resp;
    }

    private List<String> zipEntryNames(InputStreamResource resource) throws Exception {
        List<String> names = new java.util.ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(resource.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                names.add(entry.getName());
            }
        }
        return names;
    }

    @Test
    void getResource_file_returnsWrappedFileStream() throws Exception {
        GetObjectResponse fileStream = mock(GetObjectResponse.class);
        when(minioClient.getObject(any())).thenReturn(fileStream);

        InputStreamResource resource = service.getResource("report.txt");

        assertSame(fileStream, resource.getInputStream());
    }

    @Test
    void getResource_directory_returnsZipOfCollectedChildPaths() throws Exception {
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("user-files/a.txt");
        Result<Item> result = new Result<>(item);
        when(minioClient.listObjects(any())).thenReturn(List.of(result));
        GetObjectResponse stream = streamResponse("hello");
        when(minioClient.getObject(any())).thenReturn(stream);

        InputStreamResource resource = service.getResource("user-files/");

        assertEquals(List.of("user-files/a.txt"), zipEntryNames(resource));
    }

    @Test
    void getResource_emptyDirectory_returnsEmptyZip() throws Exception {
        when(minioClient.listObjects(any())).thenReturn(List.of());

        InputStreamResource resource = service.getResource("user-files/");

        assertEquals(List.of(), zipEntryNames(resource));
    }

    @Test
    void getResource_manyFiles_directoryZipAggregatesAllPaths() throws Exception {
        Item itemA = mock(Item.class);
        when(itemA.objectName()).thenReturn("user-files/a.txt");
        Item itemB = mock(Item.class);
        when(itemB.objectName()).thenReturn("user-files/b.txt");
        Item itemC = mock(Item.class);
        when(itemC.objectName()).thenReturn("user-files/docs/c.txt");
        Result<Item> resultA = new Result<>(itemA);
        Result<Item> resultB = new Result<>(itemB);
        Result<Item> resultC = new Result<>(itemC);
        when(minioClient.listObjects(any())).thenReturn(List.of(resultA, resultB, resultC));
        GetObjectResponse stream = streamResponse("x");
        when(minioClient.getObject(any())).thenReturn(stream);

        InputStreamResource resource = service.getResource("user-files/");

        assertEquals(List.of("user-files/a.txt", "user-files/b.txt", "user-files/docs/c.txt"),
                zipEntryNames(resource));
    }

    @Test
    void getResource_nonExistent_throwsObjectNotFoundException() throws Exception {
        doThrow(errorResponse("NoSuchKey", "Object does not exist"))
                .when(minioClient).statObject(any());

        ObjectNotFoundException ex = assertThrows(ObjectNotFoundException.class,
                () -> service.getResource("missing.txt"));

        assertEquals("Object doesn't exist", ex.getMessage());
    }

    @Test
    void getInfo_minioError_throwsStorageAccessException() throws Exception {
        doThrow(new InsufficientDataException("stat-boom")).when(minioClient).statObject(any());

        StorageAccessException ex = assertThrows(StorageAccessException.class,
                () -> service.getInfo("report.txt"));

        assertEquals("stat-boom", ex.getMessage());
    }

    @Test
    void getResource_directoryZipError_throwsRuntimeException() throws Exception {
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("user-files/a.txt");
        Result<Item> result = new Result<>(item);
        when(minioClient.listObjects(any())).thenReturn(List.of(result));
        RuntimeException boom = new RuntimeException("zip-boom");
        when(minioClient.getObject(any())).thenThrow(boom);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.getResource("user-files/"));

        assertSame(boom, ex.getCause());
    }

    @Test
    void delete_minioError_throwsStorageAccessException() throws Exception {
        doThrow(errorResponse("AccessDenied", "denied")).when(minioClient).removeObject(any());

        StorageAccessException ex = assertThrows(StorageAccessException.class,
                () -> service.delete("report.txt"));

        assertEquals("denied", ex.getMessage());
    }

    @Test
    void getDirectoryResources_unexpectedError_throwsRuntimeException() throws Exception {
        when(minioClient.listObjects(any())).thenReturn(List.of());
        RuntimeException boom = new RuntimeException("boom");
        doThrow(boom).when(resourceMapper).toDtos(any());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.getDirectoryResources("user-files/", true));

        assertSame(boom, ex.getCause());
    }

    @Test
    void createDirectory_unexpectedError_throwsRuntimeException() throws Exception {
        RuntimeException boom = new RuntimeException("boom");
        doThrow(boom).when(minioClient).putObject(any());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.createDirectory("user-files/"));

        assertSame(boom, ex.getCause());
    }
}