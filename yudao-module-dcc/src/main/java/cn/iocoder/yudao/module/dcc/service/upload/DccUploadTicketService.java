package cn.iocoder.yudao.module.dcc.service.upload;

public interface DccUploadTicketService {

    DccUploadTicketCreated createTicket(DccUploadTicketCreateCommand command);

    DccUploadTicketBoundFile resolveForBinding(DccUploadTicketResolveCommand command);

    void markBound(DccUploadTicketMarkBoundCommand command);
}
