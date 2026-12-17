package com.tf.stock.handler.api.v1.au.collect;

import com.tf.stock.handler.api.v1.au.collect.docs.V1AuCollectEtfPricesApiDocs;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectEtfPricesPostIndex;
import com.tf.stock.common.manager.collect.EtfHistoryService;
import com.tf.stock.handler.api.v1.au.collect.service.V1AuCollectEtfPricesService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** ETF 종가 수집 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/collect/etf-prices")
public class V1AuCollectEtfPricesController implements V1AuCollectEtfPricesApiDocs {

    private final EtfHistoryService history;

    @Override
    @PostMapping("/history")
    public EtfHistoryService.Progress collectHistory() {
        return history.start();
    }

    @Override
    @GetMapping("/history")
    public EtfHistoryService.Progress historyStatus() {
        return history.status();
    }

    private final V1AuCollectEtfPricesService etfPriceCollectionStartService;

    /**
     * 활성 ETF 전체의 일별 가격 수집을 백그라운드로 시작한다.
     */
    @Override
    @PostMapping
    public ResponseEntity<ResCollectEtfPricesPostIndex> postIndex(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            final LocalDate toDate,
            @RequestParam(defaultValue = "false") boolean full
    ) {
        return ResponseEntity.accepted().body(etfPriceCollectionStartService.postIndex(toDate, full));
    }
}
