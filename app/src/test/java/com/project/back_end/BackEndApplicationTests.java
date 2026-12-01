package com.project.back_end;

import com.mongodb.client.MongoClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:clinic-test;DB_CLOSE_DELAY=-1",
	"spring.datasource.username=sa",
	"spring.datasource.password=",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
class BackEndApplicationTests {

	@MockitoBean
	MongoClient mongoClient;

	@Test
	void contextLoads() {
	}

}
