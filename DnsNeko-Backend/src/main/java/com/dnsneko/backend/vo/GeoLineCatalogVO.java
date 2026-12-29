package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GeoLineCatalogVO {

    private GeoLineOptionVO defaultOption;

    private List<CategoryVO> categories = new ArrayList<>();

    @Data
    public static class CategoryVO {
        private String key;
        private String labelZh;
        private String labelEn;
        private List<GeoLineOptionVO> options = new ArrayList<>();
        private List<GeoRegionGroupVO> groups = new ArrayList<>();
    }
}
