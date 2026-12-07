package com.tf.stock.handler.api.v1.au.barometer.service;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupException;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupPort;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupResponse;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupResult;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotDao;
import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotItemDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.realtime.CollectionItemStatus;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshot;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshotItem;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class V1AuBarometerRealtimeCollectionService {

    private final EtfDao etfDao;
    private final List<EtfRealtimeQuoteLookupPort> etfRealtimeQuoteLookupPorts;
    private final EtfRealtimeSnapshotDao etfRealtimeSnapshotDao;
    private final EtfRealtimeSnapshotItemDao etfRealtimeSnapshotItemDao;
    private final EtfCategoryDao etfCategoryDao;
    private final V1AuBarometerEtfsService etfBarometerService;

    /**
     * 활성 ETF 전체의 현재가를 한 번의 스냅샷으로 수집한다.
     */
    @Transactional
    public ResBarometerEtfsGetPeriodsPath postRealtimeCollect() {
        // 현재 수집 대상인 활성 카테고리 안의 활성 ETF를 조회한다.
        Set<Long> activeCategoryIds = etfCategoryDao.findAllActiveOrderByDisplayOrder()
                .stream()
                .map(category -> category.getId())
                .collect(Collectors.toSet());
        List<Etf> etfs = etfDao.findAllActiveOrderByCategoryAndDisplayOrder()
                .stream()
                .filter(etf -> activeCategoryIds.contains(etf.getCategoryId()))
                .toList();
        if (etfs.isEmpty()) {
            throw new NotFoundException("Active ETF not found");
        }

        // 이번 실시간 수집 회차를 스냅샷으로 먼저 저장한다.
        EtfRealtimeSnapshot snapshot = etfRealtimeSnapshotDao.save(
                EtfRealtimeSnapshot.builder()
                        .totalCount(etfs.size())
                        .build()
        );

        // 데이터 제공자별로 ETF를 묶어 provider API 호출 단위를 만든다.
        Map<String, List<Etf>> etfsByProvider = etfs.stream()
                .collect(Collectors.groupingBy(Etf::getProvider));

        // provider별 현재가 조회 결과를 providerSymbol 기준으로 합친다.
        Map<String, EtfRealtimeQuoteLookupResult> resultsBySymbol = new HashMap<>();
        Map<String, String> failureMessageBySymbol = new HashMap<>();
        Map<String, String> failureMessageByProvider = new HashMap<>();
        for (Map.Entry<String, List<Etf>> entry : etfsByProvider.entrySet()) {
            try {
                for (EtfRealtimeQuoteLookupPort port : etfRealtimeQuoteLookupPorts) {
                    EtfRealtimeQuoteLookupResponse response = port.findLatestQuotes(
                            entry.getKey(),
                            entry.getValue().stream().map(Etf::getProviderSymbol).toList()
                    );
                    resultsBySymbol.putAll(response.results());
                    failureMessageBySymbol.putAll(response.failures());
                }
            } catch (EtfRealtimeQuoteLookupException exception) {
                failureMessageByProvider.put(entry.getKey(), exception.getMessage());
            } catch (Exception exception) {
                failureMessageByProvider.put(entry.getKey(), "실시간 현재가 조회 실패: " + exception.getMessage());
            }
        }

        int successCount = 0;
        for (Etf etf : etfs) {
            // 조회 결과가 없는 ETF도 실패 항목으로 남겨 수집 누락을 확인할 수 있게 한다.
            EtfRealtimeQuoteLookupResult result = resultsBySymbol.get(etf.getProviderSymbol());
            String failureMessage = failureMessageByProvider.getOrDefault(
                    etf.getProvider(),
                    failureMessageBySymbol.get(etf.getProviderSymbol())
            );
            boolean success = failureMessage == null && result != null;
            if (success) {
                successCount++;
            }
            EtfRealtimeSnapshotItem item = toItem(snapshot.getId(), etf, result, failureMessage);
            etfRealtimeSnapshotItemDao.save(item);
        }

        // 수집 성공/실패 건수를 스냅샷에 반영하고, 최신 실시간 바로미터 응답을 반환한다.
        snapshot.complete(successCount, etfs.size() - successCount);
        return etfBarometerService.getPeriodsPath(BarometerPeriod.REALTIME);
    }

    private EtfRealtimeSnapshotItem toItem(
            final Long snapshotId,
            final Etf etf,
            final EtfRealtimeQuoteLookupResult result,
            final String failureMessage
    ) {
        if (failureMessage != null) {
            return EtfRealtimeSnapshotItem.builder()
                    .snapshotId(snapshotId)
                    .etfId(etf.getId())
                    .ticker(etf.getTicker())
                    .providerSymbol(etf.getProviderSymbol())
                    .status(CollectionItemStatus.FAILED)
                    .message(failureMessage)
                    .build();
        }

        if (result == null) {
            return EtfRealtimeSnapshotItem.builder()
                    .snapshotId(snapshotId)
                    .etfId(etf.getId())
                    .ticker(etf.getTicker())
                    .providerSymbol(etf.getProviderSymbol())
                    .status(CollectionItemStatus.FAILED)
                    .message("Realtime quote result missing after provider lookup")
                    .build();
        }

        return EtfRealtimeSnapshotItem.builder()
                .snapshotId(snapshotId)
                .etfId(etf.getId())
                .ticker(etf.getTicker())
                .providerSymbol(result.providerSymbol())
                .price(result.price())
                .change(result.change())
                .changeRate(result.changeRate())
                .volume(result.volume())
                .tradingValue(result.tradingValue())
                .marketTime(result.marketTime())
                .status(CollectionItemStatus.SUCCESS)
                .build();
    }
}
