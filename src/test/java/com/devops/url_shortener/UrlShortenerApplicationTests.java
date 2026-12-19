package com.devops.url_shortener;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:urlshortener",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class UrlShortenerApplicationTests {

	@Autowired
	private Tracer tracer;

	@Test
	void contextLoads() {
		org.junit.jupiter.api.Assertions.assertNotNull(tracer);
	}

}
