package com.shouka.cardcatalog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.cardcatalog.dto.CatalogDtos.CategoryResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.CategoryUpsertRequest;
import com.shouka.cardcatalog.dto.CatalogDtos.DenominationResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.DenominationUpsertRequest;
import com.shouka.cardcatalog.dto.CatalogDtos.ProductResponse;
import com.shouka.cardcatalog.dto.CatalogDtos.ProductUpsertRequest;
import com.shouka.cardcatalog.mapper.CardCategoryMapper;
import com.shouka.cardcatalog.mapper.CardDenominationMapper;
import com.shouka.cardcatalog.mapper.CardProductMapper;
import com.shouka.cardcatalog.model.CardCategoryEntity;
import com.shouka.cardcatalog.model.CardDenominationEntity;
import com.shouka.cardcatalog.model.CardProductEntity;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.quotation.mapper.RecoveryRateMapper;
import com.shouka.quotation.model.RecoveryRateEntity;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardCatalogApplicationService {

    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final CardCategoryMapper categoryMapper;
    private final CardProductMapper productMapper;
    private final CardDenominationMapper denominationMapper;
    private final RecoveryRateMapper recoveryRateMapper;
    private final Clock clock;

    public CardCatalogApplicationService(
            CardCategoryMapper categoryMapper,
            CardProductMapper productMapper,
            CardDenominationMapper denominationMapper,
            RecoveryRateMapper recoveryRateMapper,
            Clock clock) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.denominationMapper = denominationMapper;
        this.recoveryRateMapper = recoveryRateMapper;
        this.clock = clock;
    }

    /** Lists enabled categories that may be shown in the public catalog. */
    public List<CategoryResponse> listVisibleCategories() {
        return listCategories(false);
    }

    /** Lists all active categories, including disabled configuration rows, for administrators. */
    public List<CategoryResponse> listAdminCategories() {
        return listCategories(true);
    }

    /** Lists public products and only their enabled, quoted denominations. */
    public List<ProductResponse> listVisibleProducts(Long categoryId) {
        return listProducts(categoryId, false);
    }

    /** Returns one enabled product or hides unavailable catalog entries with a not-found response. */
    public ProductResponse getVisibleProduct(Long productId) {
        CardProductEntity product = requireProduct(productId);
        CardCategoryEntity category = requireCategory(product.getCategoryId());
        if (!isEnabled(product.getEnabled()) || !isEnabled(category.getEnabled())) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        return toProductResponse(product, category, false);
    }

    /** Lists all card products and denominations for administrator configuration. */
    public List<ProductResponse> listAdminProducts(Long categoryId) {
        return listProducts(categoryId, true);
    }

    /** Creates a catalog category after normalizing and enforcing its stable code. */
    @Transactional
    public CategoryResponse createCategory(CategoryUpsertRequest request) {
        CardCategoryEntity entity = new CardCategoryEntity();
        applyCategory(entity, request);
        try {
            categoryMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_CATEGORY);
        }
        return toCategoryResponse(entity, true);
    }

    /** Updates an existing catalog category without changing its identity. */
    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryUpsertRequest request) {
        CardCategoryEntity entity = requireCategory(categoryId);
        applyCategory(entity, request);
        try {
            categoryMapper.updateById(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_CATEGORY);
        }
        return toCategoryResponse(entity, true);
    }

    /** Enables or disables a category while preserving its products and history. */
    @Transactional
    public CategoryResponse setCategoryEnabled(Long categoryId, boolean enabled) {
        CardCategoryEntity entity = requireCategory(categoryId);
        entity.setEnabled(enabled ? 1 : 0);
        entity.setUpdatedAt(now());
        categoryMapper.updateById(entity);
        return toCategoryResponse(entity, true);
    }

    /** Creates a product under an existing category. */
    @Transactional
    public ProductResponse createProduct(ProductUpsertRequest request) {
        CardCategoryEntity category = requireCategory(request.categoryId());
        CardProductEntity entity = new CardProductEntity();
        applyProduct(entity, request);
        try {
            productMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_PRODUCT);
        }
        return toProductResponse(entity, category, true);
    }

    /** Updates catalog metadata and may move a product to another existing category. */
    @Transactional
    public ProductResponse updateProduct(Long productId, ProductUpsertRequest request) {
        CardProductEntity entity = requireProduct(productId);
        CardCategoryEntity category = requireCategory(request.categoryId());
        applyProduct(entity, request);
        try {
            productMapper.updateById(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_PRODUCT);
        }
        return toProductResponse(entity, category, true);
    }

    /** Enables or disables a product without deleting its denominations or rate history. */
    @Transactional
    public ProductResponse setProductEnabled(Long productId, boolean enabled) {
        CardProductEntity entity = requireProduct(productId);
        entity.setEnabled(enabled ? 1 : 0);
        entity.setUpdatedAt(now());
        productMapper.updateById(entity);
        return toProductResponse(entity, requireCategory(entity.getCategoryId()), true);
    }

    /** Adds a face value to an existing product. */
    @Transactional
    public DenominationResponse createDenomination(Long productId, DenominationUpsertRequest request) {
        requireProduct(productId);
        CardDenominationEntity entity = new CardDenominationEntity();
        entity.setProductId(productId);
        applyDenomination(entity, request);
        try {
            denominationMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_DENOMINATION);
        }
        return toDenominationResponse(entity, null);
    }

    /** Updates a face value configuration while retaining its product ownership. */
    @Transactional
    public DenominationResponse updateDenomination(Long denominationId, DenominationUpsertRequest request) {
        CardDenominationEntity entity = requireDenomination(denominationId);
        applyDenomination(entity, request);
        try {
            denominationMapper.updateById(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.DUPLICATE_CARD_DENOMINATION);
        }
        return toDenominationResponse(entity, findRate(entity.getId()));
    }

    /** Enables or disables a face value while keeping its rate configuration available to administrators. */
    @Transactional
    public DenominationResponse setDenominationEnabled(Long denominationId, boolean enabled) {
        CardDenominationEntity entity = requireDenomination(denominationId);
        entity.setEnabled(enabled ? 1 : 0);
        entity.setUpdatedAt(now());
        denominationMapper.updateById(entity);
        return toDenominationResponse(entity, findRate(entity.getId()));
    }

    private List<CategoryResponse> listCategories(boolean includeDisabled) {
        return categoryMapper.selectList(new LambdaQueryWrapper<CardCategoryEntity>()
                        .eq(!includeDisabled, CardCategoryEntity::getEnabled, 1)
                        .orderByAsc(CardCategoryEntity::getSortOrder)
                        .orderByAsc(CardCategoryEntity::getId))
                .stream()
                .map(category -> toCategoryResponse(category, includeDisabled))
                .toList();
    }

    private List<ProductResponse> listProducts(Long categoryId, boolean includeDisabled) {
        Map<Long, CardCategoryEntity> categories = new LinkedHashMap<>();
        categoryMapper.selectList(new LambdaQueryWrapper<CardCategoryEntity>()
                        .eq(!includeDisabled, CardCategoryEntity::getEnabled, 1))
                .forEach(category -> categories.put(category.getId(), category));
        return productMapper.selectList(new LambdaQueryWrapper<CardProductEntity>()
                        .eq(categoryId != null, CardProductEntity::getCategoryId, categoryId)
                        .eq(!includeDisabled, CardProductEntity::getEnabled, 1)
                        .orderByAsc(CardProductEntity::getSortOrder)
                        .orderByAsc(CardProductEntity::getId))
                .stream()
                .filter(product -> categories.containsKey(product.getCategoryId()))
                .map(product -> toProductResponse(product, categories.get(product.getCategoryId()), includeDisabled))
                .toList();
    }

    private ProductResponse toProductResponse(
            CardProductEntity product, CardCategoryEntity category, boolean includeDisabled) {
        List<DenominationResponse> denominations = denominationMapper.selectList(
                        new LambdaQueryWrapper<CardDenominationEntity>()
                                .eq(CardDenominationEntity::getProductId, product.getId())
                                .eq(!includeDisabled, CardDenominationEntity::getEnabled, 1)
                                .orderByAsc(CardDenominationEntity::getSortOrder)
                                .orderByAsc(CardDenominationEntity::getFaceValue))
                .stream()
                .map(denomination -> toDenominationResponse(denomination, findRate(denomination.getId())))
                .filter(response -> includeDisabled
                        || response.recoveryRate() != null && response.recoveryRateEnabled())
                .toList();
        return new ProductResponse(
                product.getId(),
                product.getCategoryId(),
                category.getName(),
                product.getCode(),
                product.getName(),
                product.getIssuer(),
                product.getDescription(),
                product.getImageUrl(),
                product.getRedemptionInstructions(),
                valueOrZero(product.getSortOrder()),
                isEnabled(product.getEnabled()),
                denominations);
    }

    private CategoryResponse toCategoryResponse(CardCategoryEntity entity, boolean includeDisabled) {
        long productCount = productMapper.selectCount(new LambdaQueryWrapper<CardProductEntity>()
                .eq(CardProductEntity::getCategoryId, entity.getId())
                .eq(!includeDisabled, CardProductEntity::getEnabled, 1));
        return new CategoryResponse(
                entity.getId(), entity.getCode(), entity.getName(), entity.getDescription(),
                valueOrZero(entity.getSortOrder()), isEnabled(entity.getEnabled()), productCount);
    }

    private DenominationResponse toDenominationResponse(
            CardDenominationEntity entity, RecoveryRateEntity rate) {
        return new DenominationResponse(
                entity.getId(),
                entity.getProductId(),
                entity.getFaceValue(),
                valueOrZero(entity.getSortOrder()),
                isEnabled(entity.getEnabled()),
                rate == null ? null : rate.getId(),
                rate == null ? null : rate.getRecoveryRate(),
                rate != null && isEnabled(rate.getEnabled()));
    }

    private void applyCategory(CardCategoryEntity entity, CategoryUpsertRequest request) {
        entity.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        entity.setName(request.name().trim());
        entity.setDescription(trimToNull(request.description()));
        entity.setSortOrder(request.sortOrder());
        entity.setEnabled(request.enabled() ? 1 : 0);
        entity.setUpdatedAt(now());
    }

    private void applyProduct(CardProductEntity entity, ProductUpsertRequest request) {
        entity.setCategoryId(request.categoryId());
        entity.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        entity.setName(request.name().trim());
        entity.setIssuer(request.issuer().trim());
        entity.setDescription(trimToNull(request.description()));
        entity.setImageUrl(trimToNull(request.imageUrl()));
        entity.setRedemptionInstructions(trimToNull(request.redemptionInstructions()));
        entity.setSortOrder(request.sortOrder());
        entity.setEnabled(request.enabled() ? 1 : 0);
        entity.setUpdatedAt(now());
    }

    private void applyDenomination(CardDenominationEntity entity, DenominationUpsertRequest request) {
        entity.setFaceValue(request.faceValue().setScale(2, RoundingMode.UNNECESSARY));
        entity.setSortOrder(request.sortOrder());
        entity.setEnabled(request.enabled() ? 1 : 0);
        entity.setUpdatedAt(now());
    }

    private CardCategoryEntity requireCategory(Long categoryId) {
        CardCategoryEntity entity = categoryMapper.selectById(categoryId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.CARD_CATEGORY_NOT_FOUND);
        }
        return entity;
    }

    private CardProductEntity requireProduct(Long productId) {
        CardProductEntity entity = productMapper.selectById(productId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.CARD_PRODUCT_NOT_FOUND);
        }
        return entity;
    }

    private CardDenominationEntity requireDenomination(Long denominationId) {
        CardDenominationEntity entity = denominationMapper.selectById(denominationId);
        if (entity == null) {
            throw new BusinessException(ErrorCode.CARD_DENOMINATION_NOT_FOUND);
        }
        return entity;
    }

    private RecoveryRateEntity findRate(Long denominationId) {
        return recoveryRateMapper.selectOne(new LambdaQueryWrapper<RecoveryRateEntity>()
                .eq(RecoveryRateEntity::getDenominationId, denominationId));
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET);
    }

    private boolean isEnabled(Integer value) {
        return Integer.valueOf(1).equals(value);
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
