package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GeoLineOptionVO {

    private String value;

    private String labelZh;

    private String labelEn;

    private String category;

    private Boolean available;

    private List<String> keywords = new ArrayList<>();
}
