package com.innovationinventory.api.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.mock.web.MockServletContext;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WebConfigCorsTest {

    private MockMvc mockMvc;

    private AnnotationConfigWebApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestMvcConfiguration.class);
        context.refresh();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void allowsLocalhostFrontendOrigin() throws Exception {
        assertCorsPreflightAllowed("http://localhost:5173");
    }

    @Test
    void allowsLoopbackFrontendOrigin() throws Exception {
        assertCorsPreflightAllowed("http://127.0.0.1:5173");
    }

    @Test
    void allowsJsonPostPreflightForBothLocalOrigins() throws Exception {
        assertCorsPostPreflightAllowed("http://localhost:5173");
        assertCorsPostPreflightAllowed("http://127.0.0.1:5173");
    }

    @Test
    void allowsConfiguredDeployedFrontendOrigin() throws Exception {
        context.close();
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "test",
                Map.of("app.cors.allowed-origins", "https://inventory.example.com")));
        context.register(TestMvcConfiguration.class);
        context.refresh();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        assertCorsPreflightAllowed("https://inventory.example.com");
    }

    private void assertCorsPreflightAllowed(String origin) throws Exception {
        mockMvc.perform(options("/api/products")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin));
    }

    private void assertCorsPostPreflightAllowed(String origin) throws Exception {
        mockMvc.perform(options("/api/orders")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.POST.name())
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString(HttpMethod.POST.name())));
    }

    @Configuration
    @EnableWebMvc
    @Import({WebConfig.class, CorsTestController.class})
    static class TestMvcConfiguration {
    }

    @RestController
    static class CorsTestController {

        @GetMapping("/api/products")
        String getProducts() {
            return "[]";
        }

        @PostMapping("/api/orders")
        String postOrder() {
            return "{}";
        }
    }
}
