package com.dailyping.service;

import com.dailyping.model.Checkin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AIService {

    private final RestTemplate restTemplate;

    @Value("${dailyping.ai.api-url:https://api.siliconflow.cn/v1/chat/completions}")
    private String apiUrl;

    @Value("${dailyping.ai.api-key:}")
    private String apiKey;

    @Value("${dailyping.ai.model:Qwen/Qwen3-8B-Instruct}")
    private String model;

    public AIService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * 生成拟人化周报总结
     */
    public String generateWeeklyReport(List<String> parentNames, Map<String, List<Checkin>> parentCheckins) {
        if (parentCheckins.isEmpty()) {
            return "这周还没有打卡记录，记得提醒爸妈扫码报平安哦～ ❤️";
        }

        StringBuilder data = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM月dd日");

        for (String name : parentNames) {
            List<Checkin> checkins = parentCheckins.get(name);
            if (checkins == null || checkins.isEmpty()) {
                data.append(name).append("：本周未打卡\n");
                continue;
            }

            data.append(name).append("（本周打卡").append(checkins.size()).append("天）：\n");
            for (Checkin c : checkins) {
                data.append("  - ").append(c.getCheckinDate().format(fmt));
                data.append(" [").append(translateMood(c.getMood())).append("]");
                if (c.getNote() != null && !c.getNote().isEmpty()) {
                    data.append(" 备注：").append(c.getNote());
                }
                data.append("\n");
            }
        }

        String prompt = buildPrompt(data.toString());
        return callAI(prompt);
    }

    private String translateMood(String mood) {
        return switch (mood) {
            case "GOOD" -> "😊 挺好";
            case "OK" -> "🙂 还行";
            case "BAD" -> "😞 不舒服";
            default -> mood;
        };
    }

    private String buildPrompt(String data) {
        return """
                你是一位贴心的家庭周报小助手。请根据以下父母一周的打卡记录，用温暖、亲切的语气，为在外工作的子女生成一份简短的周报。

                要求：
                1. 语言要拟人化，像家人聊天一样，不要用"数据"、"统计"这类词汇
                2. 突出积极面，让子女感到安心
                3. 对于"不舒服"的记录，要温和地提及，建议关心但不制造焦虑
                4. 结尾加一句温暖的叮嘱或祝福
                5. 整体不超过200字

                打卡数据：
                """ + data + "\n\n开始生成周报：";
    }

    private String callAI(String prompt) {
        if (apiKey == null || apiKey.isEmpty()) {
            return generateFallbackReport(prompt);
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("temperature", 0.7);
            body.put("max_tokens", 300);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);
            messages.add(userMsg);
            body.put("messages", messages);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                Map result = response.getBody();
                if (result != null && result.containsKey("choices")) {
                    List<Map> choices = (List<Map>) result.get("choices");
                    if (!choices.isEmpty()) {
                        Map choice = choices.get(0);
                        Map message = (Map) choice.get("message");
                        return (String) message.get("content");
                    }
                }
            }
        } catch (Exception e) {
            // API调用失败，使用降级方案
        }

        return generateFallbackReport(prompt);
    }

    /**
     * 降级方案：当AI服务不可用时，生成简单的周报
     */
    private String generateFallbackReport(String prompt) {
        String[] blessings = {
                "周末愉快，有空回家看看～",
                "记得给爸妈打个电话，他们一定想你了 ❤️",
                "工作再忙也要照顾好自己，爸妈在家都安好～",
                "天气转凉，提醒爸妈注意保暖哦～"
        };

        // 简单统计：从 prompt 中提取本周打卡天数和心情
        int goodCount = countOccurrences(prompt, "😊 挺好");
        int badCount = countOccurrences(prompt, "😞 不舒服");
        int okCount = countOccurrences(prompt, "🙂 还行");
        int totalDays = goodCount + badCount + okCount;

        StringBuilder report = new StringBuilder();
        if (totalDays == 0) {
            report.append("这周还没有打卡记录，记得提醒爸妈扫码报平安哦～\n");
        } else if (badCount > 0) {
            report.append("这周爸妈打卡了").append(totalDays)
                    .append("天，其中有").append(badCount)
                    .append("天感觉不太舒服，记得多关心一下～\n");
        } else {
            report.append("这周爸妈状态都很不错，一共打卡")
                    .append(totalDays).append("天，你可以放心啦！\n");
        }
        report.append(blessings[new Random().nextInt(blessings.length)]);
        return report.toString();
    }

    private int countOccurrences(String text, String sub) {
        if (text == null || sub == null || sub.isEmpty())
            return 0;
        int count = 0, idx = 0;
        while ((idx = text.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }
}
