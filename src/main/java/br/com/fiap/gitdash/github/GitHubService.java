package br.com.fiap.gitdash.github;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class GitHubService {

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    public GitHubService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set(HttpHeaders.ACCEPT, "application/vnd.github+json");
        headers.set(HttpHeaders.USER_AGENT, "gitdash-app");
        return headers;
    }

    public Map<String, Object> getAuthenticatedUser(String token) {
        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(token));
        ResponseEntity<Map> res = restTemplate.exchange(
                "https://api.github.com/user",
                HttpMethod.GET,
                entity,
                Map.class
        );
        return res.getBody();
    }

    public List<RepositoryInfo> getUserRepositories(String token) {
        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(token));

        ResponseEntity<String> response = restTemplate.exchange(
                "https://api.github.com/user/repos?per_page=100&sort=updated&direction=desc",
                HttpMethod.GET,
                entity,
                String.class
        );

        List<RepositoryInfo> repoInfos = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(response.getBody());
            if (root == null || !root.isArray()) return repoInfos;

            Map<String, Object> me = getAuthenticatedUser(token);
            String myLogin = String.valueOf(me.get("login"));

            for (JsonNode repo : root) {
                String name = repo.path("name").asText();
                String description = repo.path("description").isNull() ? "" : repo.path("description").asText("");

                String ownerLogin = repo.path("owner").path("login").asText();

                String lastCommitMessage = "";
                try {
                    ResponseEntity<String> commitsRes = restTemplate.exchange(
                            "https://api.github.com/repos/" + ownerLogin + "/" + name + "/commits?per_page=1",
                            HttpMethod.GET,
                            entity,
                            String.class
                    );
                    JsonNode commits = mapper.readTree(commitsRes.getBody());
                    if (commits.isArray() && commits.size() > 0) {
                        lastCommitMessage = commits.get(0).path("commit").path("message").asText("");
                    }
                } catch (Exception ignored) { }

                int commitCount = 0;
                try {
                    ResponseEntity<String> contribRes = restTemplate.exchange(
                            "https://api.github.com/repos/" + ownerLogin + "/" + name + "/contributors?anon=1&per_page=100",
                            HttpMethod.GET,
                            entity,
                            String.class
                    );
                    JsonNode contributors = mapper.readTree(contribRes.getBody());
                    if (contributors.isArray()) {
                        for (JsonNode c : contributors) {
                            String login = Objects.toString(c.path("login").asText(null), "");
                            if (myLogin.equalsIgnoreCase(login)) {
                                commitCount = c.path("contributions").asInt(0);
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) { }

                RepositoryInfo info = new RepositoryInfo();
                info.setName(name);
                info.setDescription(description);
                info.setLastCommitMessage(lastCommitMessage);
                info.setCommitCount(commitCount);

                repoInfos.add(info);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return repoInfos;
    }
}