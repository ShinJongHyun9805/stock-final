package com.tf.stock.handler.api.v1.au.etf_categories;

import com.tf.stock.common.exception.GlobalExceptionHandler;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPostIndex;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ResEtfCategory;
import com.tf.stock.handler.api.v1.au.etf_categories.service.V1AuEtfCategoriesService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class V1AuEtfCategoriesWebTest {

    private MockMvc mockMvc;

    @Mock
    private V1AuEtfCategoriesService etfCategoryService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V1AuEtfCategoriesController(etfCategoryService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("신규 ETF 카테고리를 등록한다")
    void create() throws Exception {
        when(etfCategoryService.postIndex(any(ReqEtfCategoriesPostIndex.class)))
                .thenReturn(new ResEtfCategory(1L, "SECTOR", "미국 지수", "ETF", 1, true));

        mockMvc.perform(post("/api/v1/etf-categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SECTOR",
                                  "name": "미국 지수",
                                  "itemLabel": "ETF",
                                  "displayOrder": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/etf-categories/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("SECTOR"))
                .andExpect(jsonPath("$.name").value("미국 지수"))
                .andExpect(jsonPath("$.itemLabel").value("ETF"))
                .andExpect(jsonPath("$.displayOrder").value(1))
                .andExpect(jsonPath("$.active").value(true));
    }
}
