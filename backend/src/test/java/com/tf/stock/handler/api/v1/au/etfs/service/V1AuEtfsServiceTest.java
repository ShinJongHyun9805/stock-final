package com.tf.stock.handler.api.v1.au.etfs.service;

import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtfsGetIndex;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class V1AuEtfsServiceTest {

    @Mock
    private EtfDao etfDao;

    @Mock
    private EtfCategoryDao etfCategoryDao;

    @Test
    @DisplayName("활성 카테고리에 속한 활성 ETF만 조회한다")
    void findActiveEtfsFiltersInactiveCategoryEtfs() {
        EtfCategory activeCategory = category(1L, "INNOVATION", "혁신", true);
        EtfCategory inactiveCategory = category(2L, "SECTOR", "섹터", false);
        Etf activeCategoryEtf = etf(10L, activeCategory.getId(), "QQQ", 1);
        Etf inactiveCategoryEtf = etf(20L, inactiveCategory.getId(), "SPY", 1);
        V1AuEtfsService etfService = new V1AuEtfsService(etfDao, etfCategoryDao, List.of());

        when(etfDao.findAllActiveOrderByCategoryAndDisplayOrder())
                .thenReturn(List.of(activeCategoryEtf, inactiveCategoryEtf));
        when(etfCategoryDao.findAllActiveOrderByDisplayOrder())
                .thenReturn(List.of(activeCategory));

        List<ResEtfsGetIndex> responses = etfService.findActiveEtfs();

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().ticker()).isEqualTo("QQQ");
        assertThat(responses.getFirst().categoryName()).isEqualTo("혁신");
    }

    private EtfCategory category(Long id, String code, String name, boolean active) {
        EtfCategory category = EtfCategory.builder()
                .code(code)
                .name(name)
                .itemLabel("ETF")
                .displayOrder(1)
                .build();
        setId(category, id, "id");
        if (!active) {
            category.deactivate();
        }
        return category;
    }

    private Etf etf(Long id, Long categoryId, String ticker, int displayOrder) {
        Etf etf = Etf.builder()
                .categoryId(categoryId)
                .ticker(ticker)
                .name(ticker)
                .provider("TOSSINVEST")
                .providerSymbol(ticker)
                .displayOrder(displayOrder)
                .build();
        setId(etf, id, "id");
        return etf;
    }

    private void setId(Object target, Long id, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
