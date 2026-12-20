package com.omfgtv.docs.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;
import com.omfgtv.docs.config.StorageProperties;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PublicAccessBlockConfiguration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutPublicAccessBlockRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
public class MinioStorageService implements StorageService {

	private static final Logger log = LoggerFactory.getLogger(MinioStorageService.class);

	private final S3Client s3Client;
	private final StorageProperties properties;

	public MinioStorageService(S3Client s3Client, StorageProperties properties) {
		this.s3Client = s3Client;
		this.properties = properties;
	}

	@Override
	public void ensureBucket() {
		String bucket = properties.bucket();
		try {
			s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
		} catch (NoSuchBucketException ex) {
			s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
		} catch (S3Exception ex) {
			if (ex.statusCode() == 404) {
				s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
			} else {
				throw ex;
			}
		}
		blockPublicAccess(bucket);
	}

	@Override
	public void put(String key, InputStream content, long sizeBytes, String contentType) {
		try {
			put(key, content.readAllBytes(), contentType);
		} catch (IOException ex) {
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
		}
	}

	@Override
	public void put(String key, Path content, String contentType) {
		try {
			s3Client.putObject(
					PutObjectRequest.builder()
							.bucket(properties.bucket())
							.key(key)
							.contentType(contentType)
							.contentLength(Files.size(content))
							.build(),
					RequestBody.fromFile(content));
		} catch (IOException | RuntimeException ex) {
			log.error("Failed to store object {}", key, ex);
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
		}
	}

	@Override
	public void put(String key, byte[] content, String contentType) {
		try {
			s3Client.putObject(
					PutObjectRequest.builder()
							.bucket(properties.bucket())
							.key(key)
							.contentType(contentType)
							.contentLength((long) content.length)
							.build(),
					RequestBody.fromBytes(content));
		} catch (S3Exception ex) {
			log.error("Failed to store object {}", key, ex);
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
		}
	}

	@Override
	public InputStream get(String key) {
		try {
			return s3Client.getObject(GetObjectRequest.builder()
					.bucket(properties.bucket())
					.key(key)
					.build());
		} catch (NoSuchKeyException ex) {
			throw new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "File not found");
		} catch (S3Exception ex) {
			if (ex.statusCode() == 404) {
				throw new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "File not found");
			}
			log.error("Failed to read object {}", key, ex);
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read file");
		}
	}

	@Override
	public void delete(String key) {
		try {
			s3Client.deleteObject(DeleteObjectRequest.builder()
					.bucket(properties.bucket())
					.key(key)
					.build());
		} catch (S3Exception ex) {
			log.warn("Failed to delete object {}", key, ex);
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete file");
		}
	}

	@Override
	public void deleteAll(Collection<String> keys) {
		for (String key : keys) {
			delete(key);
		}
	}

	@Override
	public void deleteAllQuietly(Collection<String> keys) {
		for (String key : keys) {
			try {
				s3Client.deleteObject(DeleteObjectRequest.builder()
						.bucket(properties.bucket())
						.key(key)
						.build());
			} catch (S3Exception ex) {
				log.warn("Failed to delete object {} during cleanup", key, ex);
			}
		}
	}

	private void blockPublicAccess(String bucket) {
		try {
			s3Client.putPublicAccessBlock(PutPublicAccessBlockRequest.builder()
					.bucket(bucket)
					.publicAccessBlockConfiguration(PublicAccessBlockConfiguration.builder()
							.blockPublicAcls(true)
							.ignorePublicAcls(true)
							.blockPublicPolicy(true)
							.restrictPublicBuckets(true)
							.build())
					.build());
		} catch (S3Exception ex) {
			log.warn("Could not enforce private bucket access for {}", bucket);
		}
	}
}
