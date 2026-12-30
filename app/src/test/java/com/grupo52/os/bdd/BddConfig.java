package com.grupo52.os.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

// banco separado: os cenários gravam de verdade, sem rollback no fim
@CucumberContextConfiguration
@SpringBootTest(properties = "spring.datasource.url="
        + "jdbc:h2:mem:bdd;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH")
@AutoConfigureMockMvc
public class BddConfig {}
