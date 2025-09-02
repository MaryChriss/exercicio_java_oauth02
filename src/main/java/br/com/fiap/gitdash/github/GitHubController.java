package br.com.fiap.gitdash.github;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
public class GitHubController {

    private final GitHubService gitHubService;

    public GitHubController(GitHubService gitHubService) {
        this.gitHubService = gitHubService;
    }

    @GetMapping("/")
    public String home(Model model,
                       @RegisteredOAuth2AuthorizedClient("github") OAuth2AuthorizedClient authorizedClient,
                       @AuthenticationPrincipal OAuth2User principal) {

        String token = authorizedClient.getAccessToken().getTokenValue();

        Map<String, Object> me = gitHubService.getAuthenticatedUser(token);
        String name      = me.get("name")  != null ? me.get("name").toString() : me.get("login").toString();
        String avatarUrl = me.get("avatar_url").toString();
        String htmlUrl   = me.get("html_url").toString();

        List<RepositoryInfo> repos = gitHubService.getUserRepositories(token);

        model.addAttribute("name", name);
        model.addAttribute("avatar_url", avatarUrl);
        model.addAttribute("html_url", htmlUrl);
        model.addAttribute("repos", repos);

        return "user";
    }
}