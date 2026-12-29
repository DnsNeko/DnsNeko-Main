package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.ArticleService;
import com.dnsneko.backend.vo.ArticleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class PublicArticleController {

    private final ArticleService articleService;

    @GetMapping("/list")
    public Result<IPage<ArticleVO>> getArticleList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        return Result.success(articleService.getPublicArticleList(page, size, category, keyword));
    }

    @GetMapping("/{id}")
    public Result<ArticleVO> getArticleDetail(@PathVariable Long id) {
        return Result.success(articleService.getPublicArticleDetail(id));
    }
}
