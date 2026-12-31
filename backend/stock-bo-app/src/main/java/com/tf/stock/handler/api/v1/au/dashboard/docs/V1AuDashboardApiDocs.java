package com.tf.stock.handler.api.v1.au.dashboard.docs;

import com.tf.stock.common.model.chart.DailyCandle;
import com.tf.stock.common.model.chart.LiveChartEvent;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetMarketIndices;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockName;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockSearch;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/** 대시보드 API 계약. */
@Tag(name = "대시보드")
public interface V1AuDashboardApiDocs {

    @Operation(operationId = "getDashboardMarketIndices", summary = "대시보드에서 표시할 주요 시장 지수를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResDashboardGetMarketIndices> getMarketIndices();

    @Operation(operationId = "getDashboardDailyCandles", summary = "선택한 종목의 일봉을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<DailyCandle> getDailyCandles(String symbol);

    @Operation(operationId = "getDashboardMinuteCandles", summary = "선택한 종목의 1분·3분·5분봉을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    LiveChartEvent.MinuteSnapshot getMinuteCandles(String symbol, int minutes);

    @Operation(operationId = "getDashboardStockName", summary = "티커에 대응하는 종목명을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResDashboardGetStockName getStockName(String symbol);

    @Operation(operationId = "getDashboardStockSearch", summary = "종목 코드 또는 이름으로 종목을 검색한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResDashboardGetStockSearch> getStockSearch(String query);
}
