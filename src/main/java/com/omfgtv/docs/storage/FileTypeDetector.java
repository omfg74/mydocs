package com.omfgtv.docs.storage;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;

public final class FileTypeDetector {

	public record DetectedType(String contentType, String extension) {
	}

	private FileTypeDetector() {
	}

	public static DetectedType detect(byte[] header, String originalFilename) {
		if (header == null || header.length < 12) {
			throw unsupported();
		}
		if (isJpeg(header)) {
			return new DetectedType("image/jpeg", "jpg");
		}
		if (isPng(header)) {
			return new DetectedType("image/png", "png");
		}
		if (isWebp(header)) {
			return new DetectedType("image/webp", "webp");
		}
		if (isPdf(header)) {
			return new DetectedType("application/pdf", "pdf");
		}
		throw unsupported(originalFilename);
	}

	public static Optional<DetectedType> tryDetect(byte[] header) {
		try {
			return Optional.of(detect(header, "file"));
		} catch (ApiException ex) {
			return Optional.empty();
		}
	}

	private static boolean isJpeg(byte[] header) {
		return header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF;
	}

	private static boolean isPng(byte[] header) {
		byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
		return header.length >= 8 && Arrays.equals(header, 0, 8, png, 0, 8);
	}

	private static boolean isWebp(byte[] header) {
		return header.length >= 12
				&& header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
				&& header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
	}

	private static boolean isPdf(byte[] header) {
		return header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F';
	}

	private static ApiException unsupported() {
		return unsupported("file");
	}

	private static ApiException unsupported(String originalFilename) {
		String name = originalFilename == null ? "file" : originalFilename.toLowerCase(Locale.ROOT);
		return new ApiException(
				ErrorCode.UNSUPPORTED_MEDIA_TYPE,
				HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"Unsupported file type for " + name + ". Allowed: JPEG, PNG, WebP, PDF");
	}
}
