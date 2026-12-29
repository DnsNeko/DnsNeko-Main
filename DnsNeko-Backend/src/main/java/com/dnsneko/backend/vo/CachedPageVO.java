package com.dnsneko.backend.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class CachedPageVO<T> {

    private List<T> records = Collections.emptyList();
    private long total;
    private long size;
    private long current;
    private long pages;

    public static <T> CachedPageVO<T> from(IPage<T> page) {
        CachedPageVO<T> cached = new CachedPageVO<>();
        cached.setRecords(page.getRecords());
        cached.setTotal(page.getTotal());
        cached.setSize(page.getSize());
        cached.setCurrent(page.getCurrent());
        cached.setPages(page.getPages());
        return cached;
    }

    public Page<T> toPage() {
        Page<T> page = new Page<>(current > 0 ? current : 1, size > 0 ? size : 10, total);
        page.setRecords(records == null ? Collections.emptyList() : records);
        page.setPages(pages);
        return page;
    }
}
