package com.tf.stock.handler.api.v1.au.menus.service;

import com.tf.stock.common.exception.DuplicateResourceException;
import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.dao.data_source_default.MenuDao;
import com.tf.stock.dao.data_source_default.model.entity.menu.Menu;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPostIndex;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPutPath;
import com.tf.stock.handler.api.v1.au.menus.dto.ResMenu;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V1AuMenusService {

    private final MenuDao menuDao;

    /**
     * 프론트 사이드바에서 사용할 활성 메뉴 목록을 표시 순서 기준으로 조회한다.
     */
    public List<ResMenu> getIndex() {
        return menuDao.findAllActiveOrderByDisplayOrder()
                .stream()
                .map(ResMenu::from)
                .toList();
    }

    /**
     * 신규 메뉴를 등록한다.
     */
    @Transactional
    public ResMenu postIndex(final ReqMenusPostIndex request) {
        String code = normalizeCode(request.code());
        validateCreateUnique(code, request.path());

        Menu menu = Menu.builder()
                .code(code)
                .name(request.name())
                .path(request.path())
                .iconName(request.iconName())
                .displayOrder(request.displayOrder())
                .build();

        return ResMenu.from(menuDao.save(menu));
    }

    /**
     * 기존 메뉴의 운영 관리 정보를 수정한다.
     */
    @Transactional
    public ResMenu putPath(final Long id, final ReqMenusPutPath request) {
        Menu menu = getActiveMenu(id);
        String code = normalizeCode(request.code());
        validateUpdateUnique(id, code, request.path());

        menu.update(code, request.name(), request.path(), request.iconName(), request.displayOrder());
        return ResMenu.from(menu);
    }

    /**
     * 메뉴를 물리 삭제하지 않고 비활성화한다.
     */
    @Transactional
    public void deletePath(final Long id) {
        getActiveMenu(id).deactivate();
    }

    /**
     * 활성 메뉴 엔티티를 조회한다.
     */
    private Menu getActiveMenu(final Long id) {
        return menuDao.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Menu not found: " + id));
    }

    /**
     * 신규 등록 시 코드와 경로의 전역 중복을 검사한다.
     */
    private void validateCreateUnique(final String code, final String path) {
        if (menuDao.existsByCode(code)) {
            throw new DuplicateResourceException("Menu code already exists: " + code);
        }
        if (menuDao.existsByPath(path)) {
            throw new DuplicateResourceException("Menu path already exists: " + path);
        }
    }

    /**
     * 수정 시 현재 메뉴를 제외하고 코드와 경로의 중복을 검사한다.
     */
    private void validateUpdateUnique(final Long id, final String code, final String path) {
        menuDao.findByCode(code)
                .filter(menu -> !menu.getId().equals(id))
                .ifPresent(menu -> {
                    throw new DuplicateResourceException("Menu code already exists: " + code);
                });

        menuDao.findByPath(path)
                .filter(menu -> !menu.getId().equals(id))
                .ifPresent(menu -> {
                    throw new DuplicateResourceException("Menu path already exists: " + path);
                });
    }

    /**
     * 메뉴 코드 중복 검사와 저장값을 동일한 기준으로 맞춘다.
     */
    private String normalizeCode(final String code) {
        return code == null ? null : code.trim().toUpperCase();
    }
}
