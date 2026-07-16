package cn.iocoder.yudao.module.dcc.signature.service.records;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordPageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.signature.governance.vo.SignatureGovernanceRecordRespVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.file.DccControlledFileSignatureDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.file.DccControlledFileSignatureMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.signature.governance.SignatureGovernanceRecordMapper;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureImageService;
import cn.iocoder.yudao.module.dcc.service.file.DccElectronicSignatureImageSnapshot;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.awt.Color;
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
    private static final String DCC_SIGNATURE_SOURCE_TABLE = "dcc_controlled_file_signature";

    private final SignatureGovernanceRecordMapper recordMapper;
    private final DccElectronicSignatureImageService signatureImageService;
    private final DccControlledFileSignatureMapper dccSignatureMapper;

    public SignatureGovernanceRecordServiceImpl(SignatureGovernanceRecordMapper recordMapper,
                                                DccElectronicSignatureImageService signatureImageService,
                                                DccControlledFileSignatureMapper dccSignatureMapper) {
        this.recordMapper = recordMapper;
        this.signatureImageService = signatureImageService;
        this.dccSignatureMapper = dccSignatureMapper;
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
        DccElectronicSignatureImageSnapshot signatureImage = resolveSignatureImage(record);
        return new SignatureGovernanceRecordPdfArtifact(
                "electronic-signature-" + sanitizeFileNameSegment(normalizedGlobalId) + ".pdf",
                PDF_CONTENT_TYPE,
                renderRecordPdf(record, signatureImage));
    }

    private byte[] renderRecordPdf(SignatureGovernanceRecordRespVO record,
                                   DccElectronicSignatureImageSnapshot signatureImage) {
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
                y = writeColoredLine(contentStream, font, 26F, PDF_MARGIN, y, "Signature",
                        new Color(84, 86, 91));
                y = writeColoredLine(contentStream, font, 11.5F, PDF_MARGIN, y - 2F,
                        "Electronic Signature Record / 电子签名记录", new Color(74, 78, 84));
                y = writeReferenceSignatureBlock(document, contentStream, font, y - 8F, record, signatureImage);
                y = writeColoredLine(contentStream, font, 12F, PDF_MARGIN, y - 2F,
                        "Signature Metadata / 签名审计信息", new Color(74, 78, 84));
                for (PdfField field : buildPdfFields(record, signatureImage)) {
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

    private DccElectronicSignatureImageSnapshot resolveSignatureImage(SignatureGovernanceRecordRespVO record) {
        if (record.getSignerUserId() == null) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_PDF_EXPORT_FAILED, "签名人用户ID缺失，无法读取上传签名图片");
        }
        if (DCC_SIGNATURE_SOURCE_TABLE.equals(record.getSourceTable()) && record.getSourceRecordId() != null) {
            DccControlledFileSignatureDO signature = dccSignatureMapper.selectById(record.getSourceRecordId());
            return signatureImageService.verifySignatureSnapshot(signature);
        }
        return signatureImageService.requireActiveSnapshot(record.getSignerUserId());
    }

    private List<PdfField> buildPdfFields(SignatureGovernanceRecordRespVO record,
                                          DccElectronicSignatureImageSnapshot signatureImage) {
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
                field("Signature Adoption", "Uploaded Image"),
                field("Signature ID", record.getGlobalId()),
                field("签名图片文件 ID", signatureImage.getFileId()),
                field("签名图片版本", signatureImage.getVersionNo()),
                field("签名图片 Hash", signatureImage.getSha256()),
                field("签名图片校验", signatureImage.getVerifiedStatus()),
                field("证据状态", record.getEvidenceStatus()),
                field("证据 Hash", record.getEvidenceHash()),
                field("详情路径", record.getDetailPath()),
                field("PDF 生成时间", LocalDateTime.now().format(DISPLAY_TIME_FORMATTER))
        );
    }

    private float writeReferenceSignatureBlock(PDDocument document, PDPageContentStream contentStream, PDFont font,
                                               float y, SignatureGovernanceRecordRespVO record,
                                               DccElectronicSignatureImageSnapshot signatureImage)
            throws IOException {
        byte[] imageContent = signatureImage == null ? null : signatureImage.getContent();
        if (imageContent == null || imageContent.length == 0) {
            throw exception(SIGNATURE_GOVERNANCE_RECORD_PDF_EXPORT_FAILED, "签名图片内容为空");
        }
        PDImageXObject image = PDImageXObject.createFromByteArray(document, imageContent,
                "signature-image-" + value(signatureImage.getFileId()));
        float blockX = PDF_MARGIN;
        float blockWidth = PDRectangle.A4.getWidth() - PDF_MARGIN * 2;
        float blockHeight = 202F;
        float blockBottom = y - blockHeight;
        contentStream.setNonStrokingColor(new Color(238, 246, 241));
        contentStream.addRect(blockX, blockBottom, blockWidth, blockHeight);
        contentStream.fill();
        contentStream.setNonStrokingColor(new Color(229, 214, 229));
        contentStream.addRect(blockX, y - 46F, blockWidth, 46F);
        contentStream.fill();
        contentStream.setStrokingColor(new Color(211, 221, 216));
        contentStream.setLineWidth(0.8F);
        contentStream.addRect(blockX, blockBottom, blockWidth, blockHeight);
        contentStream.stroke();

        drawReferenceBracket(contentStream, blockX + 26F, y - 58F, blockBottom + 26F);
        drawReferenceShield(contentStream, blockX + 22F, y - 104F);

        float contentX = blockX + 112F;
        writeColoredLine(contentStream, font, 13F, contentX, y - 58F, "Signed by:",
                new Color(39, 42, 45));
        drawSignatureImage(contentStream, image, contentX, y - 106F, 160F, 42F);

        float detailX = contentX + 8F;
        writeColoredLine(contentStream, font, 16F, blockX + 58F, y - 28F, "Signature",
                new Color(102, 97, 104));
        writeColoredLine(contentStream, font, 13.5F, detailX, y - 118F,
                "Signer Name: " + value(record.getSignerName()), Color.BLACK);
        writeColoredLine(contentStream, font, 12.8F, detailX, y - 138F,
                "Signing Reason: " + value(record.getComment()), Color.BLACK);
        writeColoredLine(contentStream, font, 12.8F, detailX, y - 158F,
                "Signing Time: " + formatTime(record.getSignedAt()), Color.BLACK);
        writeColoredLine(contentStream, font, 10.5F, contentX, blockBottom + 19F,
                "Signature Image Hash: " + value(signatureImage.getSha256()), Color.BLACK);

        float metaY = blockBottom - 18F;
        metaY = writeLine(contentStream, font, PDF_BODY_FONT_SIZE, PDF_MARGIN, metaY,
                "Signature Adoption: Uploaded Image");
        metaY = writeLine(contentStream, font, PDF_BODY_FONT_SIZE, PDF_MARGIN, metaY,
                "Signature ID: " + value(record.getGlobalId()));
        return metaY - 10F;
    }

    private void drawSignatureImage(PDPageContentStream contentStream, PDImageXObject image,
                                    float x, float y, float maxWidth, float maxHeight) throws IOException {
        float width = Math.max(1F, image.getWidth());
        float height = Math.max(1F, image.getHeight());
        float scale = Math.min(maxWidth / width, maxHeight / height);
        float drawWidth = Math.max(1F, width * scale);
        float drawHeight = Math.max(1F, height * scale);
        contentStream.setNonStrokingColor(Color.WHITE);
        contentStream.addRect(x - 4F, y - 4F, maxWidth + 8F, maxHeight + 8F);
        contentStream.fill();
        contentStream.drawImage(image, x, y + (maxHeight - drawHeight) / 2F, drawWidth, drawHeight);
    }

    private void drawReferenceBracket(PDPageContentStream contentStream, float x, float topY, float bottomY)
            throws IOException {
        contentStream.setStrokingColor(new Color(33, 82, 145));
        contentStream.setLineWidth(1.8F);
        contentStream.moveTo(x + 32F, topY);
        contentStream.lineTo(x + 10F, topY);
        contentStream.curveTo(x + 2F, topY, x, topY - 10F, x, topY - 22F);
        contentStream.lineTo(x, bottomY + 22F);
        contentStream.curveTo(x, bottomY + 10F, x + 2F, bottomY, x + 10F, bottomY);
        contentStream.lineTo(x + 32F, bottomY);
        contentStream.stroke();
    }

    private void drawReferenceShield(PDPageContentStream contentStream, float x, float y) throws IOException {
        contentStream.setStrokingColor(new Color(30, 59, 168));
        contentStream.setNonStrokingColor(new Color(30, 59, 168));
        contentStream.setLineWidth(2F);
        contentStream.moveTo(x, y + 36F);
        contentStream.lineTo(x + 30F, y + 36F);
        contentStream.lineTo(x + 30F, y + 10F);
        contentStream.lineTo(x + 16F, y);
        contentStream.lineTo(x, y + 10F);
        contentStream.closePath();
        contentStream.fill();
        contentStream.setNonStrokingColor(new Color(238, 246, 241));
        contentStream.addRect(x + 8F, y + 12F, 14F, 16F);
        contentStream.fill();
    }

    private float writeLine(PDPageContentStream contentStream, PDFont font, float fontSize,
                            float x, float y, String text) throws IOException {
        contentStream.setNonStrokingColor(Color.BLACK);
        contentStream.beginText();
        contentStream.setFont(font, fontSize);
        contentStream.newLineAtOffset(x, y);
        contentStream.showText(text);
        contentStream.endText();
        return y - fontSize - PDF_LINE_GAP;
    }

    private float writeColoredLine(PDPageContentStream contentStream, PDFont font, float fontSize,
                                   float x, float y, String text, Color color) throws IOException {
        contentStream.setNonStrokingColor(color);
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
