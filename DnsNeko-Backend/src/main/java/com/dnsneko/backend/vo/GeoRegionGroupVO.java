package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GeoRegionGroupVO {

    private String code;

    private String labelZh;

    private String labelEn;

    private List<String> keywords = new ArrayList<>();

    private List<GeoLineOptionVO> subregions = new ArrayList<>();
}
