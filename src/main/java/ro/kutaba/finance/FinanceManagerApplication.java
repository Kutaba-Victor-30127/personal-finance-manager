package ro.kutaba.finance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Authentication is done with our own JWTs, so Spring's default in-memory user
// (the "Using generated security password" log line) is not needed and is switched off
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FinanceManagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(FinanceManagerApplication.class, args);
	}

}
