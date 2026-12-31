package com.tf.stock.handler.api.v1.au.menus;

import com.tf.stock.handler.api.v1.au.menus.docs.V1AuMenusApiDocs;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPostIndex;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPutPath;
import com.tf.stock.handler.api.v1.au.menus.dto.ResMenu;
import com.tf.stock.handler.api.v1.au.menus.service.V1AuMenusService;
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
import org.springframework.web.bind.annotation.RestController;

/** 메뉴 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/menus")
public class V1AuMenusController implements V1AuMenusApiDocs {

    private final V1AuMenusService menuService;

    /**
     * 화면 내비게이션 구성에 사용할 활성 메뉴 목록을 조회한다.
     */
    @Override
    @GetMapping
    public List<ResMenu> getIndex() {
        return menuService.getIndex();
    }

    /**
     * 신규 메뉴를 등록한다.
     */
    @Override
    @PostMapping
    public ResponseEntity<ResMenu> postIndex(@Valid @RequestBody final ReqMenusPostIndex request) {
        ResMenu response = menuService.postIndex(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/menus/" + response.id()))
                .body(response);
    }

    /**
     * 메뉴의 표시 정보와 이동 경로를 수정한다.
     */
    @Override
    @PutMapping("/{id}")
    public ResMenu putPath(
            @PathVariable final Long id,
            @Valid @RequestBody final ReqMenusPutPath request
    ) {
        return menuService.putPath(id, request);
    }

    /**
     * 메뉴를 비활성화하여 화면 노출 대상에서 제외한다.
     */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(@PathVariable final Long id) {
        menuService.deletePath(id);
        return ResponseEntity.noContent().build();
    }
}
