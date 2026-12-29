package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.config.RedisCacheConfig;
import com.dnsneko.backend.dto.ArticleSaveRequest;
import com.dnsneko.backend.entity.Article;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.ArticleMapper;
import com.dnsneko.backend.vo.ArticleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ArticleService {

    private static final Set<String> CATEGORIES = Set.of("公告", "活动", "技术", "其他");

    private final ArticleMapper articleMapper;
    private final CacheManager cacheManager;

    @Cacheable(cacheNames = RedisCacheConfig.ARTICLE_PUBLIC_LIST_CACHE, key = "#page + ':' + #size + ':' + (#category ?: '') + ':' + (#keyword ?: '')")
    public IPage<ArticleVO> getPublicArticleList(Integer page, Integer size, String category, String keyword) {
        LambdaQueryWrapper<Article> query = buildListQuery(category, keyword);
        query.eq(Article::getVisibility, 1);
        query.orderByDesc(Article::getPinned)
                .orderByDesc(Article::getPublishTime)
                .orderByDesc(Article::getId);
        return articleMapper.selectPage(new Page<>(page, size), query).convert(this::toVOWithoutContent);
    }

    @Cacheable(cacheNames = RedisCacheConfig.ARTICLE_PUBLIC_DETAIL_CACHE, key = "#id")
    public ArticleVO getPublicArticleDetail(Long id) {
        Article article = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getId, id)
                .eq(Article::getVisibility, 1)
                .last("limit 1"));
        if (article == null) {
            throw new BusinessException(404, "文章不存在或不可见");
        }
        return toVO(article);
    }

    public IPage<ArticleVO> getAdminArticleList(Integer page, Integer size, String category, Integer visibility, String keyword) {
        LambdaQueryWrapper<Article> query = buildListQuery(category, keyword);
        if (visibility != null) {
            query.eq(Article::getVisibility, visibility);
        }
        query.orderByDesc(Article::getPinned)
                .orderByDesc(Article::getPublishTime)
                .orderByDesc(Article::getId);
        return articleMapper.selectPage(new Page<>(page, size), query).convert(this::toVOWithoutContent);
    }

    public ArticleVO getAdminArticleDetail(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在");
        }
        return toVO(article);
    }

    @Transactional(rollbackFor = Exception.class)
    public void createArticle(ArticleSaveRequest request) {
        validateRequest(request);
        Article article = new Article();
        BeanUtil.copyProperties(request, article);
        article.setPublishTime(LocalDateTime.now());
        articleMapper.insert(article);
        evictArticleCaches(article.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateArticle(Long id, ArticleSaveRequest request) {
        validateRequest(request);
        Article oldArticle = articleMapper.selectById(id);
        if (oldArticle == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Article article = new Article();
        BeanUtil.copyProperties(request, article);
        article.setId(id);
        articleMapper.updateById(article);
        evictArticleCaches(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteArticle(Long id) {
        articleMapper.deleteById(id);
        evictArticleCaches(id);
    }

    private LambdaQueryWrapper<Article> buildListQuery(String category, String keyword) {
        LambdaQueryWrapper<Article> query = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) {
            query.eq(Article::getCategory, category);
        }
        if (StringUtils.hasText(keyword)) {
            query.like(Article::getTitle, keyword);
        }
        return query;
    }

    private void validateRequest(ArticleSaveRequest request) {
        if (!CATEGORIES.contains(request.getCategory())) {
            throw new BusinessException(400, "文章分类不正确");
        }
        if (request.getVisibility() == null || (request.getVisibility() != 0 && request.getVisibility() != 1)) {
            throw new BusinessException(400, "文章可见性不正确");
        }
        if (request.getPinned() == null || (request.getPinned() != 0 && request.getPinned() != 1)) {
            throw new BusinessException(400, "文章置顶状态不正确");
        }
    }

    private ArticleVO toVOWithoutContent(Article article) {
        ArticleVO vo = toVO(article);
        vo.setContent(null);
        return vo;
    }

    private ArticleVO toVO(Article article) {
        return BeanUtil.copyProperties(article, ArticleVO.class);
    }

    private void evictArticleCaches(Long articleId) {
        Cache listCache = cacheManager.getCache(RedisCacheConfig.ARTICLE_PUBLIC_LIST_CACHE);
        if (listCache != null) {
            listCache.clear();
        }
        Cache detailCache = cacheManager.getCache(RedisCacheConfig.ARTICLE_PUBLIC_DETAIL_CACHE);
        if (detailCache != null && articleId != null) {
            detailCache.evict(articleId);
        }
    }
}
