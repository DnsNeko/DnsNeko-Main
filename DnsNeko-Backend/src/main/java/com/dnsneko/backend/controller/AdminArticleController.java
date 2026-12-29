package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.ArticleSaveRequest;
import com.dnsneko.backend.service.ArticleService;
import com.dnsneko.backend.vo.ArticleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/article")
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;

    @GetMapping("/list")
    public Result<IPage<ArticleVO>> getArticleList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer visibility,
            @RequestParam(required = false) String keyword) {
        return Result.success(articleService.getAdminArticleList(page, size, category, visibility, keyword));
    }

    @GetMapping("/{id}")
    public Result<ArticleVO> getArticleDetail(@PathVariable Long id) {
        return Result.success(articleService.getAdminArticleDetail(id));
    }

    @PostMapping
    public Result<Void> createArticle(@RequestBody @Valid ArticleSaveRequest request) {
        articleService.createArticle(request);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> updateArticle(@PathVariable Long id, @RequestBody @Valid ArticleSaveRequest request) {
        articleService.updateArticle(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteArticle(@PathVariable Long id) {
        articleService.deleteArticle(id);
        return Result.success();
    }
}
