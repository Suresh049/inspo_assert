package com.inspoworks.ats.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;

@Configuration
public class AWSS3Config {

	
	@Value("${aws.access_key_id}")
	private String accessKeyId;

	
	@Value("${aws.secret_access_key}")
	private String secretAccessKey;

	
	@Value("${aws.s3.region}")
	private String region;


	@Bean
	public AmazonS3 getAmazonS3Cient() {
		final BasicAWSCredentials basicAWSCredentials = new BasicAWSCredentials(accessKeyId, secretAccessKey);
		// Replace deprecated Regions.fromName() with Regions.valueOf()
		// Convert region string to enum format (e.g., "us-east-1" -> "US_EAST_1")
		String regionEnumName = region.toUpperCase().replace("-", "_");
		Regions awsRegion;
		try {
			awsRegion = Regions.valueOf(regionEnumName);
		} catch (IllegalArgumentException e) {
			// Fallback to default region if enum value not found
			awsRegion = Regions.DEFAULT_REGION;
		}
		return AmazonS3ClientBuilder.standard().withRegion(awsRegion)
				.withCredentials(new AWSStaticCredentialsProvider(basicAWSCredentials)).build();
	}
}
