package org.mveeprojects.controllers;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.mveeprojects.CommonTestUtils;
import org.mveeprojects.model.HttpResult;
import org.mveeprojects.model.SuccessResult;
import org.mveeprojects.services.ProxyService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mveeprojects.config.ServiceName.INFO;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class HTMLControllerTest implements CommonTestUtils {

    ProxyService proxyService = mock(ProxyService.class);

    MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new HTMLController(proxyService)).build();

    @Test
    void customerSummary_adds_downstream_results_to_model() throws Exception {
        List<HttpResult> results = List.of(new SuccessResult(INFO, path, 200, id, body));
        when(proxyService.callDownstreamAPIs(id)).thenReturn(results);

        mockMvc.perform(get("/customer/summary").param("search", id))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("search", results));
    }
}
