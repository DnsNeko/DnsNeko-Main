package com.dnsneko.backend.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dnsneko.backend.vo.GeoLineCatalogVO;
import com.dnsneko.backend.vo.GeoLineOptionVO;
import com.dnsneko.backend.vo.GeoRegionGroupVO;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class PowerDnsGeoLineCatalog {

    private static final String RESOURCE = "powerdns-geo-lines.json";

    private final Map<String, GeoLineOptionVO> optionByValue = new ConcurrentHashMap<>();
    private GeoLineCatalogVO catalog;

    @PostConstruct
    public void load() {
        try (InputStream in = new ClassPathResource(RESOURCE).getInputStream()) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            JSONObject root = JSONUtil.parseObj(json);
            catalog = new GeoLineCatalogVO();
            catalog.setDefaultOption(parseOption(root.getJSONObject("default")));
            catalog.setCategories(List.of(
                    parseFlatCategory("continent", "大洲", "Continent", root.getJSONArray("continents")),
                    parseRegionCategory(root.getJSONArray("regions")),
                    parseFlatCategory("asn", "ASN", "ASN", root.getJSONArray("asns"))
            ));
            optionByValue.clear();
            registerOption(catalog.getDefaultOption());
            for (GeoLineCatalogVO.CategoryVO category : catalog.getCategories()) {
                for (GeoLineOptionVO option : category.getOptions()) {
                    registerOption(option);
                }
                for (GeoRegionGroupVO group : category.getGroups()) {
                    for (GeoLineOptionVO subregion : group.getSubregions()) {
                        registerOption(subregion);
                    }
                }
            }
            GeoLineCatalogVO.CategoryVO regionCategory = catalog.getCategories().stream()
                    .filter(category -> "region".equals(category.getKey()))
                    .findFirst()
                    .orElseThrow();
            int subregionCount = regionCategory.getGroups().stream()
                    .mapToInt(group -> group.getSubregions().size())
                    .sum();
            GeoLineCatalogVO.CategoryVO continentCategory = catalog.getCategories().stream()
                    .filter(category -> "continent".equals(category.getKey()))
                    .findFirst()
                    .orElseThrow();
            GeoLineCatalogVO.CategoryVO asnCategory = catalog.getCategories().stream()
                    .filter(category -> "asn".equals(category.getKey()))
                    .findFirst()
                    .orElseThrow();
            log.info("Loaded PowerDNS geo line catalog: {} continents, {} region groups / {} subregions, {} ASNs",
                    continentCategory.getOptions().size(),
                    regionCategory.getGroups().size(), subregionCount,
                    asnCategory.getOptions().size());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load " + RESOURCE, e);
        }
    }

    public GeoLineCatalogVO getCatalog() {
        return catalog;
    }

    public boolean isValidLine(String line) {
        if (line == null || line.isBlank() || "default".equalsIgnoreCase(line.trim())) {
            return true;
        }
        return optionByValue.containsKey(normalizeValue(line));
    }

    public GeoLineOptionVO findOption(String line) {
        if (line == null) {
            return catalog.getDefaultOption();
        }
        return optionByValue.getOrDefault(normalizeValue(line), null);
    }

    public String labelZh(String line) {
        GeoLineOptionVO option = findOption(line);
        return option != null ? option.getLabelZh() : line;
    }

    public String labelEn(String line) {
        GeoLineOptionVO option = findOption(line);
        return option != null ? option.getLabelEn() : line;
    }

    public List<GeoLineOptionVO> buildCapabilityLineOptions() {
        List<GeoLineOptionVO> options = new ArrayList<>();
        options.add(copyOption(catalog.getDefaultOption()));
        for (GeoLineCatalogVO.CategoryVO category : catalog.getCategories()) {
            for (GeoRegionGroupVO group : category.getGroups()) {
                for (GeoLineOptionVO subregion : group.getSubregions()) {
                    GeoLineOptionVO vo = copyOption(subregion);
                    vo.setCategory(category.getKey());
                    options.add(vo);
                }
            }
            for (GeoLineOptionVO option : category.getOptions()) {
                GeoLineOptionVO vo = copyOption(option);
                vo.setCategory(category.getKey());
                options.add(vo);
            }
        }
        return options;
    }

    private GeoLineCatalogVO.CategoryVO parseRegionCategory(JSONArray array) {
        GeoLineCatalogVO.CategoryVO category = new GeoLineCatalogVO.CategoryVO();
        category.setKey("region");
        category.setLabelZh("地区");
        category.setLabelEn("Region");
        List<GeoRegionGroupVO> groups = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                groups.add(parseRegionGroup(array.getJSONObject(i)));
            }
        }
        category.setGroups(groups);
        return category;
    }

    private GeoLineCatalogVO.CategoryVO parseFlatCategory(String key, String labelZh, String labelEn, JSONArray array) {
        GeoLineCatalogVO.CategoryVO category = new GeoLineCatalogVO.CategoryVO();
        category.setKey(key);
        category.setLabelZh(labelZh);
        category.setLabelEn(labelEn);
        List<GeoLineOptionVO> options = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                options.add(parseOption(array.getJSONObject(i)));
            }
        }
        category.setOptions(options);
        return category;
    }

    private GeoRegionGroupVO parseRegionGroup(JSONObject obj) {
        GeoRegionGroupVO group = new GeoRegionGroupVO();
        group.setCode(obj.getStr("code"));
        group.setLabelZh(obj.getStr("labelZh"));
        group.setLabelEn(obj.getStr("labelEn"));
        group.setKeywords(obj.getBeanList("keywords", String.class));
        List<GeoLineOptionVO> subregions = new ArrayList<>();
        JSONArray subArray = obj.getJSONArray("subregions");
        if (subArray != null) {
            for (int i = 0; i < subArray.size(); i++) {
                subregions.add(parseOption(subArray.getJSONObject(i)));
            }
        }
        group.setSubregions(subregions);
        return group;
    }

    private GeoLineOptionVO parseOption(JSONObject obj) {
        GeoLineOptionVO option = new GeoLineOptionVO();
        option.setValue(obj.getStr("value"));
        option.setLabelZh(obj.getStr("labelZh"));
        option.setLabelEn(obj.getStr("labelEn"));
        option.setKeywords(obj.getBeanList("keywords", String.class));
        option.setAvailable(true);
        return option;
    }

    private void registerOption(GeoLineOptionVO option) {
        if (option == null || option.getValue() == null) {
            return;
        }
        optionByValue.put(normalizeValue(option.getValue()), option);
    }

    private GeoLineOptionVO copyOption(GeoLineOptionVO source) {
        GeoLineOptionVO copy = new GeoLineOptionVO();
        copy.setValue(source.getValue());
        copy.setLabelZh(source.getLabelZh());
        copy.setLabelEn(source.getLabelEn());
        copy.setKeywords(source.getKeywords());
        copy.setCategory(source.getCategory());
        copy.setAvailable(source.getAvailable());
        return copy;
    }

    private String normalizeValue(String line) {
        if (line == null) {
            return "default";
        }
        String trimmed = line.trim();
        if ("default".equalsIgnoreCase(trimmed)) {
            return "default";
        }
        if (trimmed.startsWith("continent:")) {
            return "continent:" + trimmed.substring("continent:".length()).toUpperCase(Locale.ROOT);
        }
        if (trimmed.startsWith("country:")) {
            return "country:" + trimmed.substring("country:".length()).toUpperCase(Locale.ROOT);
        }
        if (trimmed.startsWith("region:")) {
            String body = trimmed.substring("region:".length());
            int dash = body.indexOf('-');
            if (dash > 0) {
                return "region:"
                        + body.substring(0, dash).toUpperCase(Locale.ROOT)
                        + "-"
                        + body.substring(dash + 1).toUpperCase(Locale.ROOT);
            }
        }
        if (trimmed.startsWith("city:")) {
            return "city:" + trimmed.substring("city:".length()).toLowerCase(Locale.ROOT);
        }
        return trimmed;
    }
}
