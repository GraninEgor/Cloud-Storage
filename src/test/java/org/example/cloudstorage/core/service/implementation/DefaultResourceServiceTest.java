package org.example.cloudstorage.core.service.implementation;

import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.InsufficientDataException;
import io.minio.messages.ErrorResponse;
import io.minio.messages.Item;
import org.example.cloudstorage.core.exception.ObjectNotFoundException;
import org.example.cloudstorage.core.exception.StorageAccessException;
import org.example.cloudstorage.core.mapper.ResourceMapper;
import org.example.cloudstorage.core.service.ZipStreamArchiver;
import org.example.cloudstorage.core.util.StoragePathResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DefaultResourceServiceTest {

    private final MinioClient minioClient = mock(MinioClient.class);
    private final ResourceMapper resourceMapper = mock(ResourceMapper.class);
    private final StoragePathResolver storagePathResolver = mock(StoragePathResolver.class);
    private final ZipStreamArchiver zipStreamArchiver = mock(ZipStreamArchiver.class);

    private final DefaultResourceService service =
            new DefaultResourceService(minioClient, resourceMapper, storagePathResolver, zipStreamArchiver);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "BUCKET_NAME", "user-files");
    }

    private void mockResolvePath() {
        when(storagePathResolver.buildAbsolutePath(anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    private ErrorResponseException errorResponse(String code, String message) {
        ErrorResponse response = mock(ErrorResponse.class);
        when(response.code()).thenReturn(code);
        when(response.message()).thenReturn(message);
        return new ErrorResponseException(response, null, "Not Found");
    }

    @Test
    void getResource_file_returnsWrappedFileStream() throws Exception {
        mockResolvePath();
        GetObjectResponse fileStream = mock(GetObjectResponse.class);
        when(minioClient.getObject(any())).thenReturn(fileStream);

        InputStreamResource resource = service.getResource("report.txt");

        assertSame(fileStream, resource.getInputStream());
    }

    @Test
    void getResource_directory_returnsZipOfCollectedChildPaths() throws Exception {
        mockResolvePath();
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("user-files/a.txt");
        @SuppressWarnings("unchecked")
        Result<Item> result = mock(Result.class);
        when(result.get()).thenReturn(item);
        when(minioClient.listObjects(any())).thenReturn(List.of(result));

        InputStream zip = new ByteArrayInputStream(new byte[0]);
        when(zipStreamArchiver.zip(any(), any())).thenReturn(zip);

        InputStreamResource resource = service.getResource("user-files/");

        assertSame(zip, resource.getInputStream());
        ArgumentCaptor<List<String>> paths = ArgumentCaptor.forClass(List.class);
        verify(zipStreamArchiver).zip(paths.capture(), any());
        assertEquals(List.of("user-files/a.txt"), paths.getValue());
    }

    @Test
    void getResource_emptyDirectory_returnsEmptyZip() throws Exception {
        mockResolvePath();
        when(minioClient.listObjects(any())).thenReturn(List.of());

        InputStream zip = new ByteArrayInputStream(new byte[0]);
        when(zipStreamArchiver.zip(any(), any())).thenReturn(zip);

        InputStreamResource resource = service.getResource("user-files/");

        assertSame(zip, resource.getInputStream());
        ArgumentCaptor<List<String>> paths = ArgumentCaptor.forClass(List.class);
        verify(zipStreamArchiver).zip(paths.capture(), any());
        assertEquals(List.of(), paths.getValue());
    }

    @Test
    void getResource_manyFiles_directoryZipAggregatesAllPaths() throws Exception {
        mockResolvePath();
        Item itemA = mock(Item.class);
        when(itemA.objectName()).thenReturn("user-files/a.txt");
        Item itemB = mock(Item.class);
        when(itemB.objectName()).thenReturn("user-files/b.txt");
        Item itemC = mock(Item.class);
        when(itemC.objectName()).thenReturn("user-files/docs/c.txt");
        @SuppressWarnings("unchecked")
        Result<Item> resultA = mock(Result.class);
        when(resultA.get()).thenReturn(itemA);
        @SuppressWarnings("unchecked")
        Result<Item> resultB = mock(Result.class);
        when(resultB.get()).thenReturn(itemB);
        @SuppressWarnings("unchecked")
        Result<Item> resultC = mock(Result.class);
        when(resultC.get()).thenReturn(itemC);
        when(minioClient.listObjects(any())).thenReturn(List.of(resultA, resultB, resultC));

        InputStream zip = new ByteArrayInputStream(new byte[0]);
        when(zipStreamArchiver.zip(any(), any())).thenReturn(zip);

        InputStreamResource resource = service.getResource("user-files/");

        assertSame(zip, resource.getInputStream());
        ArgumentCaptor<List<String>> paths = ArgumentCaptor.forClass(List.class);
        verify(zipStreamArchiver).zip(paths.capture(), any());
        assertEquals(List.of("user-files/a.txt", "user-files/b.txt", "user-files/docs/c.txt"), paths.getValue());
    }

    @Test
    void getResource_nonExistent_throwsObjectNotFoundException() throws Exception {
        mockResolvePath();
        doThrow(errorResponse("NoSuchKey", "Object does not exist"))
                .when(minioClient).statObject(any());

        ObjectNotFoundException ex = assertThrows(ObjectNotFoundException.class,
                () -> service.getResource("missing.txt"));

        assertEquals("Object doesn't exist", ex.getMessage());
    }

    @Test
    void getResource_minioError_throwsStorageAccessException() throws Exception {
        mockResolvePath();
        @SuppressWarnings("unchecked")
        Result<Item> result = mock(Result.class);
        when(result.get()).thenThrow(new InsufficientDataException("minio-boom"));
        when(minioClient.listObjects(any())).thenReturn(List.of(result));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.getResource("user-files/"));

        assertInstanceOf(StorageAccessException.class, ex.getCause());
        assertEquals("minio-boom", ex.getCause().getMessage());
    }

    @Test
    void getResource_unexpectedError_throwsRuntimeException() throws Exception {
        mockResolvePath();
        RuntimeException boom = new RuntimeException("runtime-boom");
        doThrow(boom).when(minioClient).getObject(any());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.getResource("report.txt"));

        assertSame(boom, ex.getCause());
    }

    @Test
    void getResource_directoryZipError_throwsRuntimeException() throws Exception {
        mockResolvePath();
        when(minioClient.listObjects(any())).thenReturn(List.of());
        RuntimeException boom = new RuntimeException("zip-boom");
        doThrow(boom).when(zipStreamArchiver).zip(any(), any());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.getResource("user-files/"));

        assertSame(boom, ex.getCause());
    }

    @Test
    void getResource_existenceCheckError_throwsStorageAccessException() throws Exception {
        mockResolvePath();
        doThrow(errorResponse("AccessDenied", "denied")).when(minioClient).statObject(any());

        StorageAccessException ex = assertThrows(StorageAccessException.class,
                () -> service.getResource("report.txt"));

        assertEquals("MinIO error while checking object existence", ex.getMessage());
    }
}