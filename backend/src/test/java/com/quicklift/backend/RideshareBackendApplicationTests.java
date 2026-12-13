package com.quicklift.backend;

import com.quicklift.backend.service.CityService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class RideshareBackendApplicationTests {

    @Test
    void popularCitiesIncludeSeededMetro(@org.springframework.beans.factory.annotation.Autowired CityService cities) {
        org.junit.jupiter.api.Assertions.assertTrue(cities.popularCities().stream()
            .anyMatch(city -> city.getName().equals("Mumbai")));
    }

    @Test
    void contextLoads() {
    }

}
