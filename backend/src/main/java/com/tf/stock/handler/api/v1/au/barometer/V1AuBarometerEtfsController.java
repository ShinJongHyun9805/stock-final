package com.tf.stock.handler.api.v1.au.barometer;

import com.tf.stock.handler.api.v1.au.barometer.docs.V1AuBarometerEtfsApiDocs;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import com.tf.stock.handler.api.v1.au.barometer.service.V1AuBarometerEtfsService;
import com.tf.stock.handler.api.v1.au.barometer.service.V1AuBarometerRealtimeCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ETF 바로미터 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/barometer/etfs")
public class V1AuBarometerEtfsController implements V1AuBarometerEtfsApiDocs {

    private final V1AuBarometerEtfsService etfBarometerService;
    private final V1AuBarometerRealtimeCollectionService etfRealtimeSnapshotCollectionService;

    /**
     * 가장 최근 거래일 기준 ETF 바로미터 데이터를 조회한다.
     */
    @Override
    @GetMapping
    public ResBarometerEtfsGetIndex getIndex() {
        return etfBarometerService.getIndex();
    }

    /**
     * 실시간/일별/주별 ETF 바로미터 데이터를 조회한다.
     */
    @Override
    @GetMapping("/periods/{period}")
    public ResBarometerEtfsGetPeriodsPath getPeriodsPath(@PathVariable final BarometerPeriod period) {
        return etfBarometerService.getPeriodsPath(period);
    }

    /**
     * 활성 ETF 전체의 실시간 스냅샷을 수동 수집한다.
     */
    @Override
    @PostMapping("/realtime/collect")
    public ResBarometerEtfsGetPeriodsPath postRealtimeCollect() {
        return etfRealtimeSnapshotCollectionService.postRealtimeCollect();
    }
}
