package org.example.cloudstorage.core.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import org.example.cloudstorage.api.dto.response.ResourceInfoDto;
import org.example.cloudstorage.core.database.entity.User;
import org.example.cloudstorage.core.exception.StorageAccessException;
import org.example.cloudstorage.core.security.CustomUserDetails;
import org.example.cloudstorage.core.security.service.AuthService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.HttpWaitStrategy;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@Testcontainers
@SpringBootTest
public class ResourceServiceIT {
    @Container
    static GenericContainer<?> minio = new GenericContainer<>("minio/minio:latest").withExposedPorts(9000).withEnv("MINIO_ROOT_USER", "minioadmin").withEnv("MINIO_ROOT_PASSWORD", "minioadmin").withCommand("server /data").waitingFor(new HttpWaitStrategy().forPath("/minio/health/ready").forPort(9000).withStartupTimeout(Duration.ofSeconds(60)));
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void minioProperties(DynamicPropertyRegistry registry) {
        String url = "http://" + minio.getHost() + ":" + minio.getMappedPort(9000);
        registry.add("spring.cloud.minio.url", () -> url);
        registry.add("spring.cloud.minio.access-key", () -> "minioadmin");
        registry.add("spring.cloud.minio.secret-key", () -> "minioadmin");
    }

    @Autowired
    ResourceService resourceService;
    @MockitoBean
    AuthService authService;
    @MockitoBean
    UserService userService;

    @Autowired
    MinioClient minioClient;

    @Test
    void upload_Success() {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket("user-files").build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket("user-files").build());
            }
        } catch (Exception e) {
            throw new StorageAccessException("Failed to create bucket");
        }
        User user = User.builder()
                .username("test")
                .password("passwrod")
                .build();
        CustomUserDetails mockUser = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(mockUser, null, mockUser.getAuthorities());

        SecurityContext mockContext = Mockito.mock(SecurityContext.class);
        Mockito.when(mockContext.getAuthentication()).thenReturn(authToken);
        SecurityContextHolder.setContext(mockContext);
        MockMultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", "I love dota".getBytes());
        ResourceInfoDto uploadedInfo = resourceService.upload(file, "/");
        assertNotNull(uploadedInfo);
        assertNotNull(uploadedInfo.getName());
        assertEquals(file.getOriginalFilename(), uploadedInfo.getName());
    }
}