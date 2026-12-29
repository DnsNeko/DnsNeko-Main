package com.dnsneko.backend.vo;

import lombok.Data;

/**
 * 商店商品 VO
 */
@Data
public class ShopProductVO {

    private String id;

    private String name;

    private String description;

    private Integer price;

    /** per_slot | per_domain_year | once */
    private String priceUnit;

    private Boolean disabled;

    private String disabledReason;
}
