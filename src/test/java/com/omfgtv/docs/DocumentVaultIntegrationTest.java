package com.omfgtv.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import com.omfgtv.docs.storage.FileTypeDetectorTest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class DocumentVaultIntegrationTest extends AbstractIntegrationTest {

	@LocalServerPort
	int port;

	@Autowired
	MockMvc mockMvc;

	@Autowired
	ObjectMapper objectMapper;

	private HttpClient client;
	private CookieManager cookies;

	@BeforeEach
	void setUpClient() {
		cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
		client = HttpClient.newBuilder().cookieHandler(cookies).build();
	}

	@Test
	void registerLoginUploadSearchDownloadAndHideFromOtherUser() throws Exception {
		csrf();
		JsonNode alice = register("alice@example.com", "password1234");
		assertThat(alice.get("email").asText()).isEqualTo("alice@example.com");
		assertThat(me().get("email").asText()).isEqualTo("alice@example.com");

		JsonNode document = createDocument("Passport", "паспорт.jpg", FileTypeDetectorTest.jpegHeader(), "image/jpeg");
		UUID documentId = UUID.fromString(document.get("id").asText());
		UUID fileId = UUID.fromString(document.get("files").get(0).get("id").asText());

		JsonNode page = read(request("GET", "/api/v1/documents?q=pass"));
		assertThat(page.get("totalElements").asInt()).isEqualTo(1);
		assertThat(page.get("content").get(0).get("title").asText()).isEqualTo("Passport");

		HttpResponse<byte[]> file = client.send(
				authorized(HttpRequest.newBuilder(url("/api/v1/documents/" + documentId + "/files/" + fileId)).GET()),
				HttpResponse.BodyHandlers.ofByteArray());
		assertThat(file.statusCode()).isEqualTo(200);
		assertThat(file.body()).startsWith((byte) 0xFF, (byte) 0xD8, (byte) 0xFF);
		assertThat(file.headers().firstValue("Content-Disposition").orElse(""))
				.contains("filename*=")
				.contains("UTF-8");
		assertThat(file.headers().firstValue("Content-Security-Policy").orElse(""))
				.contains("sandbox")
				.doesNotContain("allow-scripts")
				.doesNotContain("allow-same-origin");

		HttpClient bobClient = newClient();
		csrf(bobClient);
		register(bobClient, "bob@example.com", "password1234");
		assertThat(httpStatus(bobClient, "GET", "/api/v1/documents/" + documentId)).isEqualTo(404);
		assertThat(httpStatus(bobClient, "GET", "/api/v1/documents/" + documentId + "/files/" + fileId)).isEqualTo(404);

		assertThat(httpStatus("DELETE", "/api/v1/documents/" + documentId)).isEqualTo(204);
		assertThat(httpStatus("GET", "/api/v1/documents/" + documentId)).isEqualTo(404);
	}

	@Test
	void rejectsDuplicateEmailAndInvalidFileType() throws Exception {
		csrf();
		register("same@example.com", "password1234");
		csrf();
		HttpResponse<String> duplicate = sendJson(client, "POST", "/api/v1/auth/register", """
				{"email":"same@example.com","password":"password1234"}
				""");
		assertThat(duplicate.statusCode()).isEqualTo(409);
		assertThat(duplicate.body()).contains("Unable to register");
		assertThat(duplicate.body()).doesNotContain("already registered");

		HttpClient other = newClient();
		csrf(other);
		register(other, "files@example.com", "password1234");
		HttpResponse<String> invalid = multipart(other, "Notes", "notes.txt", "not-a-real-file-content".getBytes(), "text/plain");
		assertThat(invalid.statusCode()).isEqualTo(415);
	}

	@Test
	void requiresAuthenticationAndCsrf() throws Exception {
		mockMvc.perform(get("/api/v1/documents")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"nobody@example.com","password":"password1234"}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void rejectsShortPasswordAndSetsSecurityHeaders() throws Exception {
		csrf();
		HttpResponse<String> shortPassword = sendJson(client, "POST", "/api/v1/auth/register", """
				{"email":"short@example.com","password":"short-pass"}
				""");
		assertThat(shortPassword.statusCode()).isEqualTo(400);

		mockMvc.perform(get("/api/v1/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("X-Content-Type-Options", "nosniff"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("X-Frame-Options", "SAMEORIGIN"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.exists("Content-Security-Policy"))
				.andExpect(result -> {
					long csrfCookies = result.getResponse().getHeaders("Set-Cookie").stream()
							.filter(value -> value.startsWith("XSRF-TOKEN="))
							.count();
					assertThat(csrfCookies).isEqualTo(1);
				});

		mockMvc.perform(get("/assets/missing.js"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/actuator/env"))
				.andExpect(status().is3xxRedirection());

		HttpResponse<String> registration = client.send(
				HttpRequest.newBuilder(url("/api/v1/auth/registration")).GET().build(),
				HttpResponse.BodyHandlers.ofString());
		assertThat(registration.statusCode()).isEqualTo(200);
		assertThat(objectMapper.readTree(registration.body()).get("open").asBoolean()).isTrue();
	}

	private HttpClient newClient() {
		return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
	}

	private void csrf() throws Exception {
		csrf(client);
	}

	private void csrf(HttpClient httpClient) throws Exception {
		httpClient.send(HttpRequest.newBuilder(url("/api/v1/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.discarding());
	}

	private JsonNode register(String email, String password) throws Exception {
		return register(client, email, password);
	}

	private JsonNode register(HttpClient httpClient, String email, String password) throws Exception {
		HttpResponse<String> response = sendJson(httpClient, "POST", "/api/v1/auth/register", """
				{"email":"%s","password":"%s"}
				""".formatted(email, password));
		assertThat(response.statusCode()).isEqualTo(201);
		csrf(httpClient);
		return objectMapper.readTree(response.body());
	}

	private JsonNode me() throws Exception {
		return read(request("GET", "/api/v1/auth/me"));
	}

	private JsonNode createDocument(String title, String filename, byte[] content, String contentType) throws Exception {
		HttpResponse<String> response = multipart(client, title, filename, content, contentType);
		assertThat(response.statusCode()).isEqualTo(201);
		return objectMapper.readTree(response.body());
	}

	private JsonNode read(HttpRequest request) throws Exception {
		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).isEqualTo(200);
		return objectMapper.readTree(response.body());
	}

	private int httpStatus(String method, String path) throws Exception {
		return httpStatus(client, method, path);
	}

	private int httpStatus(HttpClient httpClient, String method, String path) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(url(path));
		if ("DELETE".equals(method)) {
			builder.DELETE();
		} else {
			builder.GET();
		}
		return httpClient.send(authorized(httpClient, builder), HttpResponse.BodyHandlers.discarding()).statusCode();
	}

	private HttpRequest request(String method, String path) {
		return authorized(HttpRequest.newBuilder(url(path)).method(method, HttpRequest.BodyPublishers.noBody()));
	}

	private HttpResponse<String> sendJson(HttpClient httpClient, String method, String path, String json) throws Exception {
		return httpClient.send(
				authorized(httpClient, HttpRequest.newBuilder(url(path))
						.header("Content-Type", "application/json")
						.method(method, HttpRequest.BodyPublishers.ofString(json))),
				HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> multipart(
			HttpClient httpClient,
			String title,
			String filename,
			byte[] content,
			String contentType
	) throws Exception {
		String boundary = "----docs-test-" + UUID.randomUUID();
		byte[] body = multipartBody(boundary, title, filename, content, contentType);
		return httpClient.send(
				authorized(httpClient, HttpRequest.newBuilder(url("/api/v1/documents"))
						.header("Content-Type", "multipart/form-data; boundary=" + boundary)
						.POST(HttpRequest.BodyPublishers.ofByteArray(body))),
				HttpResponse.BodyHandlers.ofString());
	}

	private HttpRequest authorized(HttpRequest.Builder builder) {
		return authorized(client, builder);
	}

	private HttpRequest authorized(HttpClient httpClient, HttpRequest.Builder builder) {
		csrfToken(httpClient).ifPresent(token -> builder.header("X-XSRF-TOKEN", token));
		return builder.build();
	}

	private java.util.Optional<String> csrfToken(HttpClient httpClient) {
		CookieManager manager = (CookieManager) httpClient.cookieHandler().orElseThrow();
		return manager.getCookieStore().getCookies().stream()
				.filter(cookie -> "XSRF-TOKEN".equals(cookie.getName()))
				.map(HttpCookie::getValue)
				.findFirst();
	}

	private URI url(String path) {
		return URI.create("http://127.0.0.1:" + port + path);
	}

	private static byte[] multipartBody(
			String boundary,
			String title,
			String filename,
			byte[] content,
			String contentType
	) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		String partHeader = "--" + boundary + "\r\n";
		out.write(partHeader.getBytes(StandardCharsets.UTF_8));
		out.write("Content-Disposition: form-data; name=\"title\"\r\n\r\n".getBytes(StandardCharsets.UTF_8));
		out.write(title.getBytes(StandardCharsets.UTF_8));
		out.write("\r\n".getBytes(StandardCharsets.UTF_8));
		out.write(partHeader.getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Disposition: form-data; name=\"files\"; filename=\"" + filename + "\"\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(("Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(content);
		out.write("\r\n".getBytes(StandardCharsets.UTF_8));
		out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
		return out.toByteArray();
	}
}
