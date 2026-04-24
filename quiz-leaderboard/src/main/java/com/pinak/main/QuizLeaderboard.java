package com.pinak.main;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;

public class QuizLeaderboard {

    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String REG_NO   = "RA2311030020040";

    public static void main(String[] args) throws Exception {

        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        Set<String> seen = new HashSet<>();

        Map<String, Integer> scoreMap = new LinkedHashMap<>();

        System.out.println("=== Starting 10 polls ===\n");

        for (int poll = 0; poll <= 9; poll++) {

            String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + poll;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Poll " + poll + " → HTTP " + response.statusCode());

            if (response.statusCode() != 200) {
                System.out.println("  [WARN] Non-200 response, skipping this poll.");
            } else {
                JsonNode root   = mapper.readTree(response.body());
                JsonNode events = root.path("events");

                int newEvents = 0;
                int dupEvents = 0;

                for (JsonNode event : events) {
                    String roundId     = event.path("roundId").asText();
                    String participant = event.path("participant").asText();
                    int    score       = event.path("score").asInt();

                    String key = roundId + "::" + participant;

                    if (seen.contains(key)) {
                        dupEvents++;
                    } else {
                        seen.add(key);
                        scoreMap.merge(participant, score, Integer::sum);
                        newEvents++;
                    }
                }

                System.out.println("  New events: " + newEvents + " | Duplicates skipped: " + dupEvents);
            }

            if (poll < 9) {
                System.out.println("  Waiting 5 seconds...\n");
                Thread.sleep(5000);
            }
        }

        List<Map.Entry<String, Integer>> leaderboard = new ArrayList<>(scoreMap.entrySet());
        leaderboard.sort((a, b) -> b.getValue() - a.getValue());

        System.out.println("\n=== Leaderboard ===");
        int grandTotal = 0;
        for (Map.Entry<String, Integer> entry : leaderboard) {
            System.out.println("  " + entry.getKey() + " → " + entry.getValue());
            grandTotal += entry.getValue();
        }
        System.out.println("Grand Total: " + grandTotal);

        ObjectNode submitBody = mapper.createObjectNode();
        submitBody.put("regNo", REG_NO);

        ArrayNode leaderboardArray = submitBody.putArray("leaderboard");
        for (Map.Entry<String, Integer> entry : leaderboard) {
            ObjectNode node = leaderboardArray.addObject();
            node.put("participant", entry.getKey());
            node.put("totalScore", entry.getValue());
        }

        String submitJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(submitBody);
        System.out.println("\n=== Submitting ===");
        System.out.println(submitJson);

        HttpRequest submitRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/quiz/submit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(submitJson))
                .build();

        HttpResponse<String> submitResponse = client.send(submitRequest, HttpResponse.BodyHandlers.ofString());
        System.out.println("\n=== Submit Response (HTTP " + submitResponse.statusCode() + ") ===");
        System.out.println(submitResponse.body());
    }
}