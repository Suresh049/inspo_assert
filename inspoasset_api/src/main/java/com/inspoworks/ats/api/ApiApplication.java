package com.inspoworks.ats.api;

import java.util.Collections;
import java.util.Formatter;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.env.Environment;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.util.ConfigUtil;

import jakarta.mail.Authenticator;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Contact;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

@ComponentScan({ "com.inspoworks.ats.api", "com.inspoworks.ats.api.security.service","com.inspoworks.ats.api.websockect","com.inspoworks.ats.api.almaha"})
@EnableSwagger2
@SpringBootApplication
@EnableScheduling
@EnableTransactionManagement
public class ApiApplication implements CommandLineRunner {

	private final Environment env;

	private static Logger logger = LogManager.getLogger(ApiApplication.class);

	public ApiApplication(Environment env) {
		this.env = env;
	}

	private Properties loadMailConfig() {
		Properties props = new Properties();
		props.setProperty("mail.transport.protocol", "smtp");
		props.setProperty("mail.smtp.host", "smtp.office365.com");
		props.setProperty("mail.smtp.port", "587");
		props.setProperty("mail.smtp.username", env.getProperty("mail.smtp.username"));
		props.setProperty(Constants.SMTPMAIL, env.getProperty(Constants.SMTPMAIL));
		props.setProperty("mail.smtp.ssl.enable", Constants.TRUE);
		props.setProperty("mail.smtp.auth", Constants.TRUE);
		props.setProperty("mail.smtp.starttls.enable", Constants.TRUE);
		return props;

	}

	public static void main(String[] args) {
		SpringApplication.run(ApiApplication.class, args);
	}

	@Override
	public void run(String... args) throws Exception {
		ConfigUtil.setPath(env.getProperty("config.path"));
		ConfigUtil.setAppLink(env.getProperty("app.url.origin"));
		ConfigUtil.setFromEmail(env.getProperty("email.from"));
		ConfigUtil.setAdminRoleId(env.getProperty("role.admin"));
		ConfigUtil.setAssetManagerRoleId(env.getProperty("role.assetmanager"));
		ConfigUtil.setEmployesRoleId(env.getProperty("role.employe"));
		ConfigUtil.setManagerRoleId(env.getProperty("role.manager"));
		ConfigUtil.setSuperAdminRoleId(env.getProperty("role.superadmin"));
		ConfigUtil.setDefaultRoleId(env.getProperty("role.default"));

		ConfigUtil.setSessionTimeout(Integer.valueOf(env.getProperty("user.session.timeout")));
		ConfigUtil.setAppPort(env.getProperty("server.port"));

		ConfigUtil.setS3AccessKey(env.getProperty("aws.access_key_id"));
		ConfigUtil.setS3Bucket(env.getProperty("aws.s3.bucket"));
		ConfigUtil.setS3SecretKey(env.getProperty("aws.secret_access_key"));
		ConfigUtil.setS3Region(env.getProperty("aws.s3.region"));
		ConfigUtil.setUri(env.getProperty("spring.data.mongodb.uri"));

		ConfigUtil.setEmailRetryCount(Integer.valueOf(env.getProperty("email.retry")));

		logger.info(env.getProperty("config.path"));
		Session session = Session.getInstance(loadMailConfig(), new Authenticator() {
			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(env.getProperty("mail.smtp.username"),
						env.getProperty(Constants.SMTPMAIL));
			}
		});

		logger.info(session);

		ConfigUtil.setSession(session);

		Formatter formatter = new Formatter();
		formatter.format("Admin - %s", ConfigUtil.getAdminRoleId());
		formatter.format("SuperAdmin - %s", ConfigUtil.getSuperAdminRoleId());

		formatter.format("AssetManager - %s", ConfigUtil.getAssetManagerRoleId());

		formatter.format("Manager - %s", ConfigUtil.getManagerRoleId());

		formatter.format("Employe - %s", ConfigUtil.getEmployesRoleId());

		logger.info("Session Timeout -> " + ConfigUtil.getSessionTimeout());
		logger.info("Email Retry -> " + ConfigUtil.getEmailRetryCount());

		logger.info(formatter);
	}

	@Bean
	@ConditionalOnProperty(name = "app.swagger.enabled", havingValue = "true", matchIfMissing = true)
	public Docket productApi() {
		return new Docket(DocumentationType.SWAGGER_2).select()
				.apis(RequestHandlerSelectors.basePackage("com.inspoworks.ats.api")).paths(PathSelectors.any()).build()
				.apiInfo(customInfo());
	}

	private ApiInfo customInfo() {

		return new ApiInfo("Users API", "CodeFiction Project", "2.0", "Terms of service",
				new Contact("Gabriel Pulga", "www.codefiction.net", "gabrieelplg@gmail.com"), "API license",
				"API license URL", Collections.emptyList());
	}

}
