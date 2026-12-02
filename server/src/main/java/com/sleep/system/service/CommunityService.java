package com.sleep.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sleep.system.common.BusinessException;
import com.sleep.system.common.UserContext;
import com.sleep.system.entity.AppUser;
import com.sleep.system.entity.CommunityPost;
import com.sleep.system.entity.PostComment;
import com.sleep.system.entity.PostLike;
import com.sleep.system.mapper.AppUserMapper;
import com.sleep.system.mapper.CommunityPostMapper;
import com.sleep.system.mapper.PostCommentMapper;
import com.sleep.system.mapper.PostLikeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 睡前社区服务
 */
@Service
@RequiredArgsConstructor
public class CommunityService {

    private final CommunityPostMapper postMapper;

    private final PostCommentMapper commentMapper;

    private final PostLikeMapper likeMapper;

    private final AppUserMapper userMapper;

    public List<Map<String, Object>> posts(String topic, String keyword) {
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<CommunityPost>()
                .eq(CommunityPost::getStatus, 1)
                .eq(topic != null && !topic.isBlank() && !"全部".equals(topic), CommunityPost::getTopic, topic)
                .like(keyword != null && !keyword.isBlank(), CommunityPost::getContent, keyword)
                .orderByDesc(CommunityPost::getCreatedAt);
        return postMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    public List<String> topics() {
        return postMapper.selectList(new LambdaQueryWrapper<CommunityPost>().eq(CommunityPost::getStatus, 1))
                .stream().map(CommunityPost::getTopic).distinct().collect(Collectors.toList());
    }

    public Map<String, Object> postDetail(Long id) {
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(404, "动态不存在");
        }
        Map<String, Object> vo = toVO(post);
        List<PostComment> comments = commentMapper.selectList(new LambdaQueryWrapper<PostComment>()
                .eq(PostComment::getPostId, id).orderByAsc(PostComment::getCreatedAt));
        vo.put("comments", comments);
        return vo;
    }

    @Transactional
    public Map<String, Object> like(Long id) {
        Long userId = UserContext.requireUserId();
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(404, "动态不存在");
        }
        PostLike exists = likeMapper.selectOne(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, id).eq(PostLike::getUserId, userId));
        boolean liked;
        if (exists == null) {
            PostLike like = new PostLike();
            like.setPostId(id);
            like.setUserId(userId);
            likeMapper.insert(like);
            post.setLikeCount((post.getLikeCount() == null ? 0 : post.getLikeCount()) + 1);
            liked = true;
        } else {
            likeMapper.deleteById(exists.getId());
            post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
            liked = false;
        }
        postMapper.updateById(post);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("liked", liked);
        result.put("likeCount", post.getLikeCount());
        return result;
    }

    @Transactional
    public Map<String, Object> comment(Long id, String content) {
        Long userId = UserContext.requireUserId();
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(404, "动态不存在");
        }
        if (content == null || content.isBlank()) {
            throw new BusinessException("评论不能为空");
        }
        AppUser user = userMapper.selectById(userId);
        PostComment comment = new PostComment();
        comment.setPostId(id);
        comment.setUserId(userId);
        comment.setAuthorName(user == null ? "我" : user.getNickname());
        comment.setAuthorColor("linear-gradient(135deg,#3C3A8F,#7A78E8)");
        comment.setContent(content);
        commentMapper.insert(comment);
        post.setCommentCount((post.getCommentCount() == null ? 0 : post.getCommentCount()) + 1);
        postMapper.updateById(post);
        return postDetail(id);
    }

    private Map<String, Object> toVO(CommunityPost post) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", post.getId());
        vo.put("userId", post.getUserId());
        vo.put("authorName", post.getAuthorName());
        vo.put("authorColor", post.getAuthorColor());
        vo.put("content", post.getContent());
        vo.put("images", post.getImages());
        vo.put("topic", post.getTopic());
        vo.put("likeCount", post.getLikeCount());
        vo.put("commentCount", post.getCommentCount());
        vo.put("createdAt", post.getCreatedAt());
        vo.put("liked", likeMapper.selectCount(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, post.getId())
                .eq(PostLike::getUserId, UserContext.getUserId())) > 0);
        return vo;
    }
}
