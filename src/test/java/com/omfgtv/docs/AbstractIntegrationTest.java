package com.omfgtv.docs;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
public abstract class AbstractIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

	@Container
	static final MinIOContainer MINIO = new MinIOContainer(
			DockerImageName.parse("pgsty/silo:distroless@sha256:48f08ae4e9e666cd609b71261c87d339b7f7b05ca9678296f5e19f954cc03cbb")
					.asCompatibleSubstituteFor("minio/minio"));

	@DynamicPropertySource
	static void registerProperties(DynamicPropertyRegistry registry) {
		registry.add("docs.storage.endpoint", MINIO::getS3URL);
		registry.add("docs.storage.access-key", MINIO::getUserName);
		registry.add("docs.storage.secret-key", MINIO::getPassword);
		registry.add("docs.storage.bucket", () -> "docs-test");
		registry.add("docs.auth.registration-enabled", () -> "true");
	}
}
