package cn.iocoder.yudao.module.showroom.content.service;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductComment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ShowroomProductCommentService {

    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_RESOLVED = "RESOLVED";

    private long commentIdSequence = 1L;
    private final Map<Long, ShowroomProductComment> comments = new LinkedHashMap<>();

    public ShowroomProductComment createThread(Long productId, Long targetRevisionId, Long changeRequestId,
                                               ShowroomCommentAnchorType anchorType, String anchorKey,
                                               Long createdBy, String content) {
        requireNonNull(productId, "SHOWROOM_TARGET_NOT_FOUND: product id is required");
        requireNonNull(targetRevisionId, "SHOWROOM_TARGET_NOT_FOUND: target revision id is required");
        requireNonNull(createdBy, "SHOWROOM_ROLE_BINDING_MISSING: comment author is required");
        requireText(content, "SHOWROOM_REQUIRED_FIELD_MISSING: comment content is required");
        validateAnchor(anchorType, anchorKey, changeRequestId);
        ShowroomProductComment comment = new ShowroomProductComment(commentIdSequence++, productId, targetRevisionId,
                changeRequestId, null, anchorType, anchorKey, content, STATUS_OPEN, createdBy, null);
        comments.put(comment.commentId(), comment);
        return comment;
    }

    public ShowroomProductComment reply(Long parentCommentId, Long createdBy, String content) {
        ShowroomProductComment parent = requireComment(parentCommentId);
        requireNonNull(createdBy, "SHOWROOM_ROLE_BINDING_MISSING: reply author is required");
        requireText(content, "SHOWROOM_REQUIRED_FIELD_MISSING: reply content is required");
        ShowroomProductComment reply = new ShowroomProductComment(commentIdSequence++, parent.productId(),
                parent.targetRevisionId(), parent.changeRequestId(), parent.commentId(), parent.anchorType(),
                parent.anchorKey(), content, STATUS_OPEN, createdBy, null);
        comments.put(reply.commentId(), reply);
        return reply;
    }

    public ShowroomProductComment resolve(Long commentId, Long resolvedBy) {
        ShowroomProductComment comment = requireComment(commentId);
        requireNonNull(resolvedBy, "SHOWROOM_ROLE_BINDING_MISSING: resolver is required");
        ShowroomProductComment resolved = new ShowroomProductComment(comment.commentId(), comment.productId(),
                comment.targetRevisionId(), comment.changeRequestId(), comment.parentCommentId(),
                comment.anchorType(), comment.anchorKey(), comment.content(), STATUS_RESOLVED,
                comment.createdBy(), resolvedBy);
        comments.put(commentId, resolved);
        return resolved;
    }

    public List<ShowroomProductComment> pageByProduct(Long productId, ShowroomCommentAnchorType anchorType,
                                                      String anchorKey, Long changeRequestId) {
        requireNonNull(productId, "SHOWROOM_TARGET_NOT_FOUND: product id is required");
        List<ShowroomProductComment> result = new ArrayList<>();
        for (ShowroomProductComment comment : comments.values()) {
            if (!productId.equals(comment.productId())) {
                continue;
            }
            if (anchorType != null && anchorType != comment.anchorType()) {
                continue;
            }
            if (anchorKey != null && !anchorKey.equals(comment.anchorKey())) {
                continue;
            }
            if (changeRequestId != null && !changeRequestId.equals(comment.changeRequestId())) {
                continue;
            }
            result.add(comment);
        }
        return List.copyOf(result);
    }

    private ShowroomProductComment requireComment(Long commentId) {
        requireNonNull(commentId, "SHOWROOM_TARGET_NOT_FOUND: comment id is required");
        ShowroomProductComment comment = comments.get(commentId);
        if (comment == null) {
            throw new IllegalStateException("SHOWROOM_TARGET_NOT_FOUND: product comment not found");
        }
        return comment;
    }

    private static void validateAnchor(ShowroomCommentAnchorType anchorType, String anchorKey, Long changeRequestId) {
        requireNonNull(anchorType, "SHOWROOM_DISCUSSION_TARGET_INVALID: anchor type is required");
        if (anchorType == ShowroomCommentAnchorType.CHANGE_REQUEST) {
            if (changeRequestId == null || hasText(anchorKey)) {
                throw new IllegalStateException("SHOWROOM_DISCUSSION_TARGET_INVALID: change request anchor requires only change_request_id");
            }
            return;
        }
        if (!hasText(anchorKey) || changeRequestId != null) {
            throw new IllegalStateException("SHOWROOM_DISCUSSION_TARGET_INVALID: field or module anchor requires only anchor_key");
        }
    }

    private static void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
    }

    private static String requireText(String value, String message) {
        if (!hasText(value)) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
