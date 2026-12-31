package com.tf.stock.handler.api.v1.au.menus;

import com.tf.stock.common.exception.GlobalExceptionHandler;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPostIndex;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPutPath;
import com.tf.stock.handler.api.v1.au.menus.dto.ResMenu;
import com.tf.stock.handler.api.v1.au.menus.service.V1AuMenusService;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class V1AuMenusWebTest {

    private MockMvc mockMvc;

    @Mock
    private V1AuMenusService menuService;

    /**
     * MenuController를 standalone MockMvc로 구성한다.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V1AuMenusController(menuService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    /**
     * 활성 메뉴 목록 조회 요청이 200 OK와 메뉴 배열을 반환하는지 검증한다.
     */
    @Test
    @DisplayName("활성 메뉴 목록을 조회한다")
    void findActiveMenus() throws Exception {
        when(menuService.getIndex()).thenReturn(List.of(
                new ResMenu(1L, "DASHBOARD", "대시보드", "/dashboard", "LayoutDashboard", 1, true),
                new ResMenu(2L, "BAROMETER", "ETF 바로미터", "/barometer", "BarChart3", 2, true)
        ));

        mockMvc.perform(get("/api/v1/menus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("DASHBOARD"))
                .andExpect(jsonPath("$[0].name").value("대시보드"))
                .andExpect(jsonPath("$[0].path").value("/dashboard"))
                .andExpect(jsonPath("$[0].iconName").value("LayoutDashboard"))
                .andExpect(jsonPath("$[0].displayOrder").value(1))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[1].code").value("BAROMETER"));
    }

    /**
     * 메뉴 등록 요청이 201 Created와 Location 헤더를 반환하는지 검증한다.
     */
    @Test
    @DisplayName("신규 메뉴를 등록한다")
    void create() throws Exception {
        when(menuService.postIndex(any(ReqMenusPostIndex.class)))
                .thenReturn(new ResMenu(1L, "DASHBOARD", "대시보드", "/dashboard", "LayoutDashboard", 1, true));

        mockMvc.perform(post("/api/v1/menus")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "dashboard",
                                  "name": "대시보드",
                                  "path": "/dashboard",
                                  "iconName": "LayoutDashboard",
                                  "displayOrder": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/menus/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("DASHBOARD"))
                .andExpect(jsonPath("$.name").value("대시보드"));
    }

    /**
     * 메뉴 등록 request 검증 실패 시 400 Bad Request를 반환하는지 검증한다.
     */
    @Test
    @DisplayName("메뉴 등록 요청값이 유효하지 않으면 400을 반환한다")
    void createInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/menus")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "",
                                  "name": "대시보드",
                                  "path": "/dashboard",
                                  "iconName": "LayoutDashboard",
                                  "displayOrder": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    /**
     * 메뉴 수정 요청이 200 OK와 수정된 메뉴를 반환하는지 검증한다.
     */
    @Test
    @DisplayName("메뉴 정보를 수정한다")
    void update() throws Exception {
        when(menuService.putPath(eq(1L), any(ReqMenusPutPath.class)))
                .thenReturn(new ResMenu(1L, "DASHBOARD", "대시보드", "/dashboard", "LayoutDashboard", 1, true));

        mockMvc.perform(put("/api/v1/menus/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "dashboard",
                                  "name": "대시보드",
                                  "path": "/dashboard",
                                  "iconName": "LayoutDashboard",
                                  "displayOrder": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("DASHBOARD"));
    }

    /**
     * 메뉴 비활성화 요청이 204 No Content를 반환하고 서비스에 위임되는지 검증한다.
     */
    @Test
    @DisplayName("메뉴를 비활성화한다")
    void deactivate() throws Exception {
        doNothing().when(menuService).deletePath(1L);

        mockMvc.perform(delete("/api/v1/menus/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(menuService).deletePath(1L);
    }
}
