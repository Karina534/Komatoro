package org.project.komatoroproductivity;

import org.springframework.boot.SpringApplication;

public class TestKomatoroProductivityApplication {

	public static void main(String[] args) {
		SpringApplication.from(KomatoroProductivityApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
