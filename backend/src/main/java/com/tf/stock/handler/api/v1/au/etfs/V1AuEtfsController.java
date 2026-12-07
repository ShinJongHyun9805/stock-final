package com.tf.stock.handler.api.v1.au.etfs;

import com.tf.stock.handler.api.v1.au.etfs.docs.V1AuEtfsApiDocs;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayInfo;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayOrder;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPostIndex;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPutPath;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtf;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.etfs.service.V1AuEtfsService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** ETF 관리 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/etfs")
public class V1AuEtfsController implements V1AuEtfsApiDocs {

    private final V1AuEtfsService etfService;

    /**
     * 활성 ETF 목록을 카테고리 정보와 함께 조회한다.
     */
    @Override
    @GetMapping
    public List<ResEtfsGetIndex> getIndex(
            @RequestParam(defaultValue = "false") final boolean includeInactive
    ) {
        return etfService.getIndex(includeInactive);
    }

    /**
     * 신규 ETF 티커를 등록한다.
     */
    @Override
    @PostMapping
    public ResponseEntity<ResEtf> postIndex(@Valid @RequestBody final ReqEtfsPostIndex request) {
        ResEtf response = etfService.postIndex(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/etfs/" + response.id()))
                .body(response);
    }

    /**
     * ETF의 소속 카테고리와 표시/수집 정보를 수정한다.
     */
    @Override
    @PutMapping("/{id}")
    public ResEtf putPath(
            @PathVariable final Long id,
            @Valid @RequestBody final ReqEtfsPutPath request
    ) {
        return etfService.putPath(id, request);
    }

    /**
     * ETF의 카테고리 내 정렬 순서만 수정한다.
     */
    @Override
    @PatchMapping("/{id}/display-order")
    public ResEtf patchPathDisplayOrder(
            @PathVariable final Long id,
            @Valid @RequestBody final ReqEtfsPatchPathDisplayOrder request
    ) {
        return etfService.patchPathDisplayOrder(id, request);
    }

    /**
     * ETF의 화면 표시명과 정렬 순서를 수정한다.
     */
    @Override
    @PatchMapping("/{id}/display-info")
    public ResEtf patchPathDisplayInfo(
            @PathVariable final Long id,
            @Valid @RequestBody final ReqEtfsPatchPathDisplayInfo request
    ) {
        return etfService.patchPathDisplayInfo(id, request);
    }

    /**
     * ETF를 비활성화한다.
     */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(@PathVariable final Long id) {
        etfService.deletePath(id);
        return ResponseEntity.noContent().build();
    }
}
