package com.xyz.carrentalservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for OpenAPI documentation.
 */
@Configuration
public class OpenApiConfig {
	 @Bean
	    public OpenAPI carRentalOpenAPI() {
	        return new OpenAPI()
	                .info(new Info()
	                        .title("XYZ Car Rental - Booking Service API")
	                        .description("Microservice for confirming and retrieving car rental bookings")
	                        .version("1.0.0")
	                        .contact(new Contact()
	                                .name("XYZ Car Rental Serviice Team")
	                                .email("team@xyz-car-rental.com"))
	                        .license(new License()
	                                .name("Proprietary")));
	    }
}
