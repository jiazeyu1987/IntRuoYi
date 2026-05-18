package cn.iocoder.yudao.module.showroom.content;

import cn.iocoder.yudao.module.showroom.content.model.ShowroomCommentAnchorType;
import cn.iocoder.yudao.module.showroom.content.model.ShowroomProductComment;
import cn.iocoder.yudao.module.showroom.content.service.ShowroomProductCommentService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowroomDiscussionContentTest {

    private final ShowroomProductCommentService commentService = new ShowroomProductCommentService();

    @Test
    void discussionShouldKeepAnchorIdentityAcrossRepliesAndResolution() {
        ShowroomProductComment thread = commentService.createThread(10L, 100L, null,
                ShowroomCommentAnchorType.FIELD, "core_selling_points", 701L, "请补充卖点");
        ShowroomProductComment reply = commentService.reply(thread.commentId(), 702L, "已补充");
        ShowroomProductComment resolved = commentService.resolve(thread.commentId(), 703L);

        assertEquals(thread.productId(), reply.productId());
        assertEquals(thread.targetRevisionId(), reply.targetRevisionId());
        assertEquals(thread.anchorType(), reply.anchorType());
        assertEquals(thread.anchorKey(), reply.anchorKey());
        assertEquals("RESOLVED", resolved.status());
        assertEquals(2, commentService.pageByProduct(10L, ShowroomCommentAnchorType.FIELD, "core_selling_points", null)
                .size());
    }

    @Test
    void changeRequestAnchorShouldRequireChangeRequestId() {
        IllegalStateException missingAnchor = assertThrows(IllegalStateException.class,
                () -> commentService.createThread(10L, 100L, null,
                        ShowroomCommentAnchorType.CHANGE_REQUEST, null, 701L, "审批讨论"));

        assertTrue(missingAnchor.getMessage().contains("SHOWROOM_DISCUSSION_TARGET_INVALID"));
    }

}
