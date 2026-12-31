package com.tf.stock.handler.api.v1.au.barometer.docs;

import com.tf.stock.handler.api.v1.au.barometer.dto.ResSpyClose;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfStock;
import java.util.List;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfHistory;
import java.time.LocalDate;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/** ETF 바로미터 API 계약. */
@Tag(name = "ETF 바로미터")
public interface V1AuBarometerEtfsApiDocs {

    @Operation(operationId = "getBarometerEtfsIndex", summary = "가장 최근 거래일 기준 ETF 바로미터 데이터를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResBarometerEtfsGetIndex getIndex();

    @Operation(operationId = "getBarometerEtfsPeriodsPath", summary = "일별/주별 ETF 바로미터 데이터를 조회한다.",
            description = "일별은 직전 거래일과 기준일, 주별은 직전 5거래일과 최근 5거래일의 평균 종가와 일평균 거래대금을 비교한다. tradeDates는 오래된 순이다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResBarometerEtfsGetPeriodsPath getPeriodsPath(BarometerPeriod period, LocalDate asOf);

    @Operation(operationId = "getEtfRankingSpy", summary = "저장된 ETF 거래일 기준으로 랭킹 비교용 SPY 종가를 조회한다.")
    List<ResSpyClose> getSpy(LocalDate asOf);

    @Operation(operationId = "getEtfHistory", summary = "기준일 이하 최근 400개 저장 거래일의 ETF OHLCV와 일봉 연결 정보를 조회한다.")
    ResEtfHistory getHistory(LocalDate asOf);

    @Operation(operationId = "getEtfStocks", summary = "ETF에 등록된 주요 구성종목과 편입 비중(%)을 표시 순서대로 조회한다.")
    List<ResEtfStock> getStocks(Long etfId);
}
