package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.Assessment;
import com.sleep.system.entity.AssessmentQuestion;
import com.sleep.system.entity.AssessmentRecord;
import com.sleep.system.mapper.AssessmentMapper;
import com.sleep.system.mapper.AssessmentQuestionMapper;
import com.sleep.system.mapper.AssessmentRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 睡眠测评服务
 */
@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentMapper assessmentMapper;

    private final AssessmentQuestionMapper questionMapper;

    private final AssessmentRecordMapper recordMapper;

    private final ObjectMapper objectMapper;

    public List<Map<String, Object>> list() {
        List<AssessmentRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AssessmentRecord>()
                .eq(AssessmentRecord::getUserId, UserContext.getUserId())
                .orderByDesc(AssessmentRecord::getCreatedAt));
        Map<Long, AssessmentRecord> latest = new LinkedHashMap<>();
        for (AssessmentRecord record : records) {
            latest.putIfAbsent(record.getAssessmentId(), record);
        }
        return assessmentMapper.selectList(new LambdaQueryWrapper<Assessment>()
                        .eq(Assessment::getStatus, 1).orderByAsc(Assessment::getId))
                .stream().map(item -> {
                    Map<String, Object> vo = toVO(item);
                    AssessmentRecord record = latest.get(item.getId());
                    vo.put("finished", record != null);
                    vo.put("lastScore", record == null ? null : record.getScore());
                    vo.put("lastLevel", record == null ? null : record.getLevel());
                    return vo;
                }).collect(Collectors.toList());
    }

    public Map<String, Object> detail(Long id) {
        Assessment assessment = assessmentMapper.selectById(id);
        if (assessment == null) {
            throw new BusinessException(404, "测评不存在");
        }
        Map<String, Object> vo = toVO(assessment);
        List<AssessmentQuestion> questions = questionMapper.selectList(new LambdaQueryWrapper<AssessmentQuestion>()
                .eq(AssessmentQuestion::getAssessmentId, id).orderByAsc(AssessmentQuestion::getSort));
        List<Map<String, Object>> questionList = new ArrayList<>();
        for (AssessmentQuestion question : questions) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", question.getId());
            item.put("sort", question.getSort());
            item.put("title", question.getTitle());
            item.put("options", parseOptions(question.getOptions()));
            questionList.add(item);
        }
        vo.put("questions", questionList);
        return vo;
    }

    public Map<String, Object> submit(Long assessmentId, List<Integer> answers) {
        Long userId = UserContext.requireUserId();
        Assessment assessment = assessmentMapper.selectById(assessmentId);
        if (assessment == null) {
            throw new BusinessException(404, "测评不存在");
        }
        List<AssessmentQuestion> questions = questionMapper.selectList(new LambdaQueryWrapper<AssessmentQuestion>()
                .eq(AssessmentQuestion::getAssessmentId, assessmentId).orderByAsc(AssessmentQuestion::getSort));
        if (answers == null || answers.size() != questions.size()) {
            throw new BusinessException("请完成全部题目");
        }
        int total = 0;
        List<Integer> scores = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            List<Map<String, Object>> options = parseOptions(questions.get(i).getOptions());
            int index = answers.get(i);
            if (index < 0 || index >= options.size()) {
                throw new BusinessException("答案不合法");
            }
            int score = ((Number) options.get(index).get("score")).intValue();
            scores.add(score);
            total += score;
        }
        String level = levelOf(assessment, total, questions.size());
        String suggestion = suggestionOf(assessment, level);
        AssessmentRecord record = new AssessmentRecord();
        record.setUserId(userId);
        record.setAssessmentId(assessmentId);
        record.setScore(total);
        record.setLevel(level);
        record.setSuggestion(suggestion);
        record.setAnswers(toJson(answers));
        record.setDimensionScores(toJson(dimensions(questions.size(), scores)));
        recordMapper.insert(record);
        return recordDetail(record.getId());
    }

    public List<Map<String, Object>> records() {
        List<AssessmentRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AssessmentRecord>()
                .eq(AssessmentRecord::getUserId, UserContext.requireUserId())
                .orderByDesc(AssessmentRecord::getCreatedAt));
        return records.stream().map(record -> {
            Assessment assessment = assessmentMapper.selectById(record.getAssessmentId());
            Map<String, Object> vo = toVO(assessment);
            vo.put("recordId", record.getId());
            vo.put("score", record.getScore());
            vo.put("level", record.getLevel());
            vo.put("createdAt", record.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    public Map<String, Object> recordDetail(Long recordId) {
        AssessmentRecord record = recordMapper.selectById(recordId);
        if (record == null || !record.getUserId().equals(UserContext.requireUserId())) {
            throw new BusinessException(404, "测评记录不存在");
        }
        Assessment assessment = assessmentMapper.selectById(record.getAssessmentId());
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("recordId", record.getId());
        vo.put("assessment", toVO(assessment));
        vo.put("score", record.getScore());
        vo.put("level", record.getLevel());
        vo.put("suggestion", record.getSuggestion());
        vo.put("dimensions", fromJson(record.getDimensionScores()));
        vo.put("answers", fromJson(record.getAnswers()));
        vo.put("createdAt", record.getCreatedAt());
        vo.put("tips", List.of("连续记录两周，观察分数变化趋势。", "如果分数持续偏高，建议预约助眠师做进一步评估。"));
        return vo;
    }

    private List<Map<String, Object>> dimensions(int questionCount, List<Integer> scores) {
        List<Map<String, Object>> list = new ArrayList<>();
        String[] names = {"入睡表现", "维持表现", "日间影响"};
        int size = (int) Math.ceil(questionCount / 3.0);
        for (int i = 0; i < 3; i++) {
            int from = Math.min(scores.size(), i * size);
            int to = Math.min(scores.size(), from + size);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names[i]);
            item.put("score", scores.subList(from, to).stream().mapToInt(Integer::intValue).sum());
            list.add(item);
        }
        return list;
    }

    private String levelOf(Assessment assessment, int total, int questionCount) {
        if ("ISI".equals(assessment.getShortName())) {
            if (total <= 7) {
                return "无临床意义失眠";
            }
            if (total <= 14) {
                return "轻度失眠";
            }
            if (total <= 21) {
                return "中度失眠";
            }
            return "重度失眠";
        }
        double rate = total / (double) Math.max(1, questionCount * 3);
        if (rate < 0.3) {
            return "状态良好";
        }
        if (rate < 0.6) {
            return "需要关注";
        }
        return "建议改善";
    }

    private String suggestionOf(Assessment assessment, String level) {
        if (level.contains("重度")) {
            return "你的失眠已对生活造成明显影响，建议尽快预约专业助眠师，并进行系统评估。";
        }
        if (level.contains("中度")) {
            return "建议固定起床时间，睡前进行呼吸放松练习，并连续两周记录睡眠，观察变化。";
        }
        if (level.contains("轻度")) {
            return "整体可控，优先减少睡前屏幕时间与咖啡因摄入，保持规律作息。";
        }
        if ("状态良好".equals(level)) {
            return "你的睡眠状态整体不错，继续保持当前节奏，留意压力变化即可。";
        }
        return "可以从作息、环境与饮食三个方面逐项调整，先从最容易执行的一项开始。";
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseOptions(String json) {
        try {
            List<String> raw = objectMapper.readValue(json, List.class);
            List<Map<String, Object>> options = new ArrayList<>();
            for (String item : raw) {
                String[] parts = item.split("\\|");
                Map<String, Object> option = new LinkedHashMap<>();
                option.put("label", parts[0]);
                option.put("score", parts.length > 1 ? Integer.parseInt(parts[1]) : 0);
                options.add(option);
            }
            return options;
        } catch (Exception error) {
            return List.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception error) {
            return "[]";
        }
    }

    private Object fromJson(String json) {
        try {
            return json == null ? List.of() : objectMapper.readValue(json, Object.class);
        } catch (Exception error) {
            return List.of();
        }
    }

    private Map<String, Object> toVO(Assessment assessment) {
        Map<String, Object> vo = new LinkedHashMap<>();
        if (assessment == null) {
            return vo;
        }
        vo.put("id", assessment.getId());
        vo.put("title", assessment.getTitle());
        vo.put("shortName", assessment.getShortName());
        vo.put("description", assessment.getDescription());
        vo.put("questionCount", assessment.getQuestionCount());
        vo.put("durationMinutes", assessment.getDurationMinutes());
        vo.put("participants", assessment.getParticipants());
        vo.put("coverColor", assessment.getCoverColor());
        return vo;
    }
}
