package cn.iocoder.yudao.module.dcc.signature.service.records;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordRespVO;
import cn.iocoder.yudao.module.dcc.dal.mysql.signature.governance.SignatureGovernanceRecordMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.SIGNATURE_GOVERNANCE_RECORD_NOT_EXISTS;
import static cn.iocoder.yudao.module.dcc.enums.ErrorCodeConstants.SIGNATURE_GOVERNANCE_RECORD_PDF_EXPORT_FAILED;

@Service
public class SignatureGovernanceRecordServiceImpl implements SignatureGovernanceRecordService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final String PDF_FONT_PATH = "C:/Windows/Fonts/simhei.ttf";
    private static final DateTimeFormatter DISPLAY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final float PDF_MARGIN = 42F;
    private static final float PDF_BODY_FONT_SIZE = 10.5F;
    private static final float PDF_TITLE_FONT_SIZE = 18F;
    private static final float PDF_LINE_GAP = 6F;

    private final SignatureGovernanceRecordMapper recordMapper;

    public SignatureGovernanceRecordServiceImpl(SignatureGovernanceRecordMapper recordMapper) {
        this.recordMapper = recordMapper;
    }

    @Override
    public PageResult<SignatureGovernanceRecordRespVO> getPage(SignatureGovernanceRecordPageReqVO reqVO) {
        IPage<SignatureGovernanceRecordRespVO> page = new Page<>(reqVO.getPageNo(), reqVO.getPageSize());
        IPage<SignatureGovernanceRecordRespVO> result = recordMapper.selectSignatureRecordPage(page, reqVO);
        List<SignatureGovernanceRecordRespVO> records = result.getRecords();
        return new PageResult<>(records == null ? List.of() : records, result.getTotal());
    }

    @Override
    public SignatureGovernanceRecordPdfArtifact exportRecordPdf(String globalId) {
        String normalizedGlobalId = StrUtil.trim(globalId);
        if (StrUtil.isBlank(normalizedGlobalId)) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_NOT_EXISTS, globalId);
        }
        SignatureGovernanceRecordRespVO record = recordMapper.selectSignatureRecordByGlobalId(normalizedGlobalId);
        if (record == null) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_NOT_EXISTS, normalizedGlobalId);
        }
        return new SignatureGovernanceRecordPdfArtifact(
                "electronic-signature-" + sanitizeFileNameSegment(normalizedGlobalId) + ".pdf",
                PDF_CONTENT_TYPE,
                renderRecordPdf(record));
    }

    private byte[] renderRecordPdf(SignatureGovernanceRecordRespVO record) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            File fontFile = new File(PDF_FONT_PATH);
            if (!fontFile.isFile()) {
                throw exception(SIGNATURE_GOVERNANCE_RECORD_PDF_EXPORT_FAILED, "缺少字体文件 " + PDF_FONT_PATH);
            }
            PDFont font = PDType0Font.load(document, fontFile);
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                float y = PDRectangle.A4.getHeight() - PDF_MARGIN;
                y = writeLine(contentStream, font, PDF_TITLE_FONT_SIZE, PDF_MARGIN, y, "电子签名记录");
                y = writeLine(contentStream, font, 11.5F, PDF_MARGIN, y - 4F, "Electronic Signature Record");
                y -= 12F;
                for (PdfField field : buildPdfFields(record)) {
                    y = writeWrappedLine(contentStream, font, PDF_BODY_FONT_SIZE, PDF_MARGIN, y,
                            field.label() + "：" + field.value());
                }
            }
            document.save(outputStream);
            return outputStream.toByteArray();
        } catch (ServiceException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_PDF_EXPORT_FAILED, ex.getMessage());
        }
    }

    private List<PdfField> buildPdfFields(SignatureGovernanceRecordRespVO record) {
        return List.of(
                field("全局记录 ID", record.getGlobalId()),
                field("来源", value(record.getSourceLabel()) + " / " + value(record.getSourceCode())),
                field("来源表", record.getSourceTable()),
                field("来源记录 ID", record.getSourceRecordId()),
                field("业务记录", value(record.getBusinessRecordCode()) + " / " + value(record.getBusinessRecordId())),
                field("业务名称", record.getBusinessRecordName()),
                field("签名人", value(record.getSignerName()) + " / 用户ID " + value(record.getSignerUserId())),
                field("部门/岗位", value(record.getActorDeptNameSnapshot()) + " / " + value(record.getActorPostNamesSnapshot())),
                field("角色", record.getActorRoleNamesSnapshot()),
                field("签名动作", value(record.getActionLabel()) + " / " + value(record.getActionCode())),
                field("签名含义", value(record.getMeaningLabel()) + " / " + value(record.getMeaningCode())),
                field("签名意见", record.getComment()),
                field("签名时间", formatTime(record.getSignedAt())),
                field("证据状态", record.getEvidenceStatus()),
                field("证据 Hash", record.getEvidenceHash()),
                field("详情路径", record.getDetailPath()),
                field("PDF 生成时间", LocalDateTime.now().format(DISPLAY_TIME_FORMATTER))
        );
    }

    private float writeLine(PDPageContentStream contentStream, PDFont font, float fontSize,
                            float x, float y, String text) throws IOException {
        contentStream.beginText();
        contentStream.setFont(font, fontSize);
        contentStream.newLineAtOffset(x, y);
        contentStream.showText(text);
        contentStream.endText();
        return y - fontSize - PDF_LINE_GAP;
    }

    private float writeWrappedLine(PDPageContentStream contentStream, PDFont font, float fontSize,
                                   float x, float y, String text) throws IOException {
        float width = PDRectangle.A4.getWidth() - PDF_MARGIN * 2;
        List<String> lines = wrapText(text, font, fontSize, width);
        float cursorY = y;
        for (String line : lines) {
            cursorY = writeLine(contentStream, font, fontSize, x, cursorY, line);
        }
        return cursorY - 2F;
    }

    private List<String> wrapText(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String normalizedText = value(text);
        StringBuilder line = new StringBuilder();
        for (int index = 0; index < normalizedText.length(); index++) {
            String next = normalizedText.substring(index, index + 1);
            String candidate = line + next;
            if (!line.isEmpty() && stringWidth(font, fontSize, candidate) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(next);
            } else {
                line.append(next);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private float stringWidth(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(text) / 1000F * fontSize;
    }

    private String sanitizeFileNameSegment(String value) {
        String trimmed = StrUtil.trim(value);
        if (StrUtil.isBlank(trimmed)) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_NOT_EXISTS, value);
        }
        return trimmed.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
    }

    private static PdfField field(String label, Object value) {
        return new PdfField(label, value(value));
    }

    private static String formatTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME_FORMATTER);
    }

    private static String value(Object value) {
        String text = Objects.toString(value, "").trim();
        return StrUtil.isBlank(text) ? "-" : text;
    }

    private record PdfField(String label, String value) {
    }
}
