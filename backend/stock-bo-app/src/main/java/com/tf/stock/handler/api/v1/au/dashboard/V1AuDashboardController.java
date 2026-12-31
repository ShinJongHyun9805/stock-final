package com.tf.stock.handler.api.v1.au.dashboard;

import com.tf.stock.common.exception.ApiErrorResponse;
import com.tf.stock.common.external.dashboard.DailyCandleLookupPort;
import com.tf.stock.common.external.dashboard.StockTickerCatalogPort;
import com.tf.stock.common.model.chart.DailyCandle;
import com.tf.stock.common.model.chart.LiveChartEvent;
import com.tf.stock.handler.api.v1.au.dashboard.docs.V1AuDashboardApiDocs;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetMarketIndices;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockName;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockSearch;
import com.tf.stock.handler.api.v1.au.dashboard.service.V1AuDashboardChartService;
import com.tf.stock.handler.api.v1.au.dashboard.service.V1AuDashboardMarketService;
import com.tf.stock.handler.api.v1.au.dashboard.service.V1AuDashboardTickerService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 대시보드 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dashboard")
public class V1AuDashboardController implements V1AuDashboardApiDocs {

    private final V1AuDashboardMarketService dashboardMarketService;
    private final V1AuDashboardChartService dashboardChartService;
    private final V1AuDashboardTickerService stockTickerService;

    /**
     * 대시보드에서 표시할 주요 시장 지수를 조회한다.
     */
    @Override
    @GetMapping("/market-indices")
    public List<ResDashboardGetMarketIndices> getMarketIndices() {
        return dashboardMarketService.getMarketIndices();
    }

    @Override
    @GetMapping("/daily-candles")
    public List<DailyCandle> getDailyCandles(@RequestParam(defaultValue = "") final String symbol) {
        return dashboardChartService.getDailyCandles(symbol);
    }

    @Override
    @GetMapping("/minute-candles")
    public LiveChartEvent.MinuteSnapshot getMinuteCandles(@RequestParam final String symbol, @RequestParam final int minutes) {
        return dashboardChartService.getMinuteCandles(symbol, minutes);
    }

    @Override
    @GetMapping("/stock-name")
    public ResDashboardGetStockName getStockName(@RequestParam(defaultValue = "") final String symbol) {
        return dashboardChartService.getStockName(symbol);
    }

    @Override
    @GetMapping("/stock-search")
    public List<ResDashboardGetStockSearch> getStockSearch(@RequestParam(defaultValue = "") final String query) {
        return stockTickerService.getStockSearch(query);
    }

    @ExceptionHandler(StockTickerCatalogPort.LookupException.class)
    public ResponseEntity<ApiErrorResponse> handleStockCatalogFailure() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiErrorResponse.of(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "STOCK_CATALOG_UNAVAILABLE",
                "종목 목록을 불러오지 못했습니다. 잠시 후 다시 시도하거나 종목 코드 또는 티커를 입력해 주세요."
        ));
    }

    @ExceptionHandler(DailyCandleLookupPort.LookupException.class)
    public ResponseEntity<ApiErrorResponse> handleCandleLookupFailure() {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(ApiErrorResponse.of(
                HttpStatus.BAD_GATEWAY.value(),
                "CANDLE_LOOKUP_FAILED",
                "캔들을 조회하지 못했습니다. 종목 코드와 토스증권 API 설정을 확인해 주세요."
        ));
    }
}
