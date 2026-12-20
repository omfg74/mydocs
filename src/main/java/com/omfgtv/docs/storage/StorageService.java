package com.omfgtv.docs.storage;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Collection;

public interface StorageService {

	void ensureBucket();

	void put(String key, InputStream content, long sizeBytes, String contentType);

	void put(String key, Path content, String contentType);

	void put(String key, byte[] content, String contentType);

	InputStream get(String key);

	void delete(String key);

	void deleteAll(Collection<String> keys);

	void deleteAllQuietly(Collection<String> keys);
}
