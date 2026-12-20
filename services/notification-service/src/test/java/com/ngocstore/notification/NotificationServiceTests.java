package com.ngocstore.notification;

import com.ngocstore.notification.service.NotificationDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationDispatcher dispatcher;

    @Test
    void processesAllDomainEventsAndMasksPhoneInRecentFeed() throws Exception {
        dispatcher.processEvent(
                NotificationDispatcher.TOPIC_ORDER_CREATED,
                "{\"eventType\":\"ORDER_CREATED\",\"orderCode\":\"NGOC100001\",\"shopName\":\"Bảo Các\",\"salerName\":\"Trần Quý Bảo\",\"customerName\":\"Minh Thư\",\"customerPhone\":\"0988776655\",\"totalAmount\":28500000}"
        );
        dispatcher.processEvent(
                NotificationDispatcher.TOPIC_PAYMENT_VERIFIED,
                "{\"eventType\":\"PAYMENT_MATCHED\",\"status\":\"MATCHED\",\"orderCode\":\"NGOC100001\",\"shopName\":\"Bảo Các\",\"bankAccount\":\"0988776655\",\"receivedAmount\":28500000,\"paidAmount\":28500000,\"totalAmount\":28500000,\"referenceNumber\":\"FT999\",\"customerName\":\"Minh Thư\",\"customerPhone\":\"0988776655\"}"
        );
        dispatcher.processEvent(
                NotificationDispatcher.TOPIC_SHIPPING_UPDATED,
                "{\"eventType\":\"SHIPPING_UPDATED\",\"orderCode\":\"NGOC100001\",\"shippingStatus\":\"SHIPPING\",\"shippingCarrier\":\"Viettel Post\",\"trackingNumber\":\"VTP888\",\"customerName\":\"Minh Thư\",\"customerPhone\":\"0988776655\"}"
        );

        mockMvc.perform(get("/api/notifications/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("notification-service"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.consumedEvents", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.lastEventTopic").value(NotificationDispatcher.TOPIC_SHIPPING_UPDATED));

        mockMvc.perform(get("/api/notifications/recent").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[2].summary", containsString("098****655")))
                .andExpect(jsonPath("$[2].summary", not(containsString("0988776655"))));
    }
}
