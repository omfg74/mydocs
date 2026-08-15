package com.omfgtv.docs.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.omfgtv.docs.common.ApiException;

public class FileTypeDetectorTest {

	@Test
	void detectsJpegPngWebpAndPdf() {
		assertThat(FileTypeDetector.detect(jpegHeader(), "a.jpg").contentType()).isEqualTo("image/jpeg");
		assertThat(FileTypeDetector.detect(pngHeader(), "a.png").contentType()).isEqualTo("image/png");
		assertThat(FileTypeDetector.detect(webpHeader(), "a.webp").contentType()).isEqualTo("image/webp");
		assertThat(FileTypeDetector.detect(pdfHeader(), "a.pdf").contentType()).isEqualTo("application/pdf");
	}

	@Test
	void rejectsUnknownBytes() {
		byte[] header = "not-a-real-file".repeat(2).getBytes();
		assertThatThrownBy(() -> FileTypeDetector.detect(header, "note.txt"))
				.isInstanceOf(ApiException.class);
	}

	public static byte[] jpegHeader() {
		byte[] bytes = new byte[16];
		bytes[0] = (byte) 0xFF;
		bytes[1] = (byte) 0xD8;
		bytes[2] = (byte) 0xFF;
		return bytes;
	}

	static byte[] pngHeader() {
		return new byte[] {
				(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
				0, 0, 0, 0
		};
	}

	static byte[] webpHeader() {
		return new byte[] {
				'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'
		};
	}

	static byte[] pdfHeader() {
		byte[] bytes = new byte[16];
		bytes[0] = '%';
		bytes[1] = 'P';
		bytes[2] = 'D';
		bytes[3] = 'F';
		return bytes;
	}
}
