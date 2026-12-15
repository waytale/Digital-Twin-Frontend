package hu.digital_twin.controller;

import hu.digital_twin.monitor.CounterService;
import hu.digital_twin.service.io.RequestHandlerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DigitalTwinControllerTest {

    private MockMvc mockMvc;
    private RequestHandlerService requestHandlerService;
    private CounterService counterService;

    @BeforeEach
    void setUp() {
        requestHandlerService = mock(RequestHandlerService.class);
        counterService = mock(CounterService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new DigitalTwinController(
                        requestHandlerService,
                        counterService
                ))
                .build();
    }

    @Test
    void acceptsValidSimulatorRequest() throws Exception {
        when(requestHandlerService.handleRequest(any())).thenReturn(
                Map.of("status", "ACCEPTED", "requestType", "UPDATE")
        );

        mockMvc.perform(post("/simulator/request")
                        .contentType("application/json")
                        .content("""
                                {
                                  "requestType": "UPDATE",
                                  "vmsCount": 1,
                                  "vmData": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.requestType").value("UPDATE"));

        verify(counterService).increment();
    }

    @Test
    void reportsMalformedJsonAsServerError() throws Exception {
        mockMvc.perform(post("/simulator/request")
                        .contentType("application/json")
                        .content("{invalid-json"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAILED"));

        verifyNoInteractions(requestHandlerService);
    }

}
