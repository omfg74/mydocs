package com.omfgtv.docs.storage;

import java.io.InputStream;
import java.util.Collection;

public interface StorageService {

	void ensureBucket();

	void put(String key, InputStream content, long sizeBytes, String contentType);

	InputStream get(String key);

	void delete(String key);

	void deleteAll(Collection<String> keys);
}
