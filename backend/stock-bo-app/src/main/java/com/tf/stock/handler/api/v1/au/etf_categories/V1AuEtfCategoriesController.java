package com.tf.stock.handler.api.v1.au.etf_categories;

import com.tf.stock.handler.api.v1.au.etf_categories.docs.V1AuEtfCategoriesApiDocs;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPostIndex;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPutPath;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ResEtfCategory;
import com.tf.stock.handler.api.v1.au.etf_categories.service.V1AuEtfCategoriesService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** ETF 카테고리 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/etf-categories")
public class V1AuEtfCategoriesController implements V1AuEtfCategoriesApiDocs {

    private final V1AuEtfCategoriesService etfCategoryService;

    /**
     * 기본값은 활성 카테고리만 조회하고, 관리 화면에서는 includeInactive=true로 전체 카테고리를 조회한다.
     */
    @Override
    @GetMapping
    public List<ResEtfCategory> getIndex(
            @RequestParam(defaultValue = "false") final boolean includeInactive
    ) {
        return etfCategoryService.getIndex(includeInactive);
    }

    /**
     * 신규 ETF 카테고리를 등록한다.
     */
    @Override
    @PostMapping
    public ResponseEntity<ResEtfCategory> postIndex(@Valid @RequestBody final ReqEtfCategoriesPostIndex request) {
        ResEtfCategory response = etfCategoryService.postIndex(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/etf-categories/" + response.id()))
                .body(response);
    }

    /**
     * ETF 카테고리의 표시 정보, 순서, 활성 상태를 수정한다.
     */
    @Override
    @PutMapping("/{id}")
    public ResEtfCategory putPath(
            @PathVariable final Long id,
            @Valid @RequestBody final ReqEtfCategoriesPutPath request
    ) {
        return etfCategoryService.putPath(id, request);
    }

    /**
     * ETF 카테고리를 비활성화한다.
     */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(@PathVariable final Long id) {
        etfCategoryService.deletePath(id);
        return ResponseEntity.noContent().build();
    }
}
