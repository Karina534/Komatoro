package org.project.komatoroidentity;

import org.springframework.boot.SpringApplication;

public class TestKomatoroIdentityApplication {

	public static void main(String[] args) {
		SpringApplication.from(KomatoroIdentityApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
