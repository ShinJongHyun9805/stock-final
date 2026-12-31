package com.tf.stock.handler.api.v1.au.barometer;

import com.tf.stock.handler.api.v1.au.barometer.dto.ResSpyClose;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfStock;
import java.util.List;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfHistory;
import java.time.LocalDate;
import com.tf.stock.handler.api.v1.au.barometer.docs.V1AuBarometerEtfsApiDocs;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import com.tf.stock.handler.api.v1.au.barometer.service.V1AuBarometerEtfsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ETF 바로미터 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/barometer/etfs")
public class V1AuBarometerEtfsController implements V1AuBarometerEtfsApiDocs {

    private final V1AuBarometerEtfsService etfBarometerService;

    /**
     * 가장 최근 거래일 기준 ETF 바로미터 데이터를 조회한다.
     */
    @Override
    @GetMapping
    public ResBarometerEtfsGetIndex getIndex() {
        return etfBarometerService.getIndex();
    }

    /**
     * 일별/주별 ETF 바로미터 데이터를 조회한다.
     */
    @Override
    @GetMapping("/periods/{period}")
    public ResBarometerEtfsGetPeriodsPath getPeriodsPath(@PathVariable final BarometerPeriod period, @RequestParam(required = false) LocalDate asOf) {
        return etfBarometerService.getPeriodsPath(period, asOf);
    }

    @Override
    @GetMapping("/spy")
    public List<ResSpyClose> getSpy(@RequestParam LocalDate asOf) {
        return etfBarometerService.getSpy(asOf);
    }

    @Override
    @GetMapping("/history")
    public ResEtfHistory getHistory(@RequestParam(required = false) LocalDate asOf) {
        return etfBarometerService.getHistory(asOf);
    }

    @Override
    @GetMapping("/{etfId}/stocks")
    public List<ResEtfStock> getStocks(@PathVariable Long etfId) {
        return etfBarometerService.getStocks(etfId);
    }
}
