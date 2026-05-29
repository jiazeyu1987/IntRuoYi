package cn.iocoder.yudao.module.dcc.service.upload;

import java.time.LocalDateTime;

public interface DccUploadTicketService {

    DccUploadTicketCreated createTicket(DccUploadTicketCreateCommand command);

    DccUploadTicketBoundFile resolveForBinding(DccUploadTicketResolveCommand command);

    void markBound(DccUploadTicketMarkBoundCommand command);

    int cleanupExpiredTemporaryFiles(LocalDateTime cleanupTime, int limit) throws Exception;
}
