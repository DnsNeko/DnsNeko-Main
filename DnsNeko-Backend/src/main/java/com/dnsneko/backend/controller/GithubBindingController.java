package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.GithubBindingService;
import com.dnsneko.backend.vo.GithubAuthorizeVO;
import com.dnsneko.backend.vo.GithubBindingStatusVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/github/binding")
@RequiredArgsConstructor
public class GithubBindingController {

    private final GithubBindingService githubBindingService;

    @GetMapping("/status")
    public Result<GithubBindingStatusVO> getStatus(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(githubBindingService.getBindingStatus(userId));
    }

    @PostMapping("/authorize")
    @AccountRateLimit(key = "github:binding", limit = 3, windowSeconds = 60, errorCode = "RATE_GITHUB_BINDING", message = "GitHub 绑定操作过于频繁，请稍后再试")
    public Result<GithubAuthorizeVO> authorize(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(githubBindingService.createAuthorizeUrl(userId));
    }

    @GetMapping("/callback")
    public void callback(@RequestParam(required = false) String code,
                         @RequestParam(required = false) String state,
                         HttpServletResponse response) throws IOException {
        String redirectUrl = githubBindingService.handleCallback(code, state);
        response.sendRedirect(redirectUrl);
    }
}
