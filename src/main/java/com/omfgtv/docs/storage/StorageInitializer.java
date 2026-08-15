package com.omfgtv.docs.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StorageInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(StorageInitializer.class);

	private final StorageService storageService;

	public StorageInitializer(StorageService storageService) {
		this.storageService = storageService;
	}

	@Override
	public void run(ApplicationArguments args) throws InterruptedException {
		Exception last = null;
		for (int attempt = 1; attempt <= 30; attempt++) {
			try {
				storageService.ensureBucket();
				return;
			} catch (Exception ex) {
				last = ex;
				log.warn("Object storage is not ready yet (attempt {})", attempt);
				Thread.sleep(1000);
			}
		}
		if (last != null) {
			throw new IllegalStateException("Unable to initialize object storage", last);
		}
	}
}
